package com.noframe.transfer.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.tag.entity.BlogTag;
import com.noframe.transfer.dto.ImportedContent;
import com.noframe.transfer.util.MarkdownFrontMatter;
import com.noframe.transfer.util.ObsidianMarkdownParser;
import com.noframe.transfer.vo.ExportArchiveVO;
import com.noframe.transfer.vo.ExportArticleVO;
import com.noframe.transfer.vo.ExportNoteVO;
import com.noframe.transfer.vo.ImportResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 内容导入导出服务。
 *
 * <p>导出：把文章 / 笔记渲染成「YAML frontmatter + Markdown 正文」打包为 ZIP，
 * 普通用户只能导出自己的文章，管理员可导出全站文章与全部笔记（BlogNote 没有作者字段）。</p>
 *
 * <p>导入：解析 Obsidian 仓库 ZIP 中的 Markdown，创建为草稿文章或笔记。
 * 全程在内存中流式读取，逐条限制文件数量、单文件大小与总解压体积以防 zip bomb，
 * 并拒绝越级路径（zip slip）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentTransferService {

    /** 导入目标：文章草稿 */
    public static final String TARGET_ARTICLE = "ARTICLE";

    /** 导入目标：笔记草稿（仅管理员） */
    public static final String TARGET_NOTE = "NOTE";

    /** 单次最多处理的 Markdown 文件数 */
    private static final int MAX_MARKDOWN_FILES = 500;

    /** 单次最多扫描的 ZIP 条目数 */
    private static final int MAX_ZIP_ENTRIES = 5000;

    /** 上传压缩包大小上限 */
    private static final long MAX_UPLOAD_BYTES = 20L * 1024 * 1024;

    /** 单个 Markdown 文件大小上限 */
    private static final long MAX_MARKDOWN_BYTES = 2L * 1024 * 1024;

    /** 解压内容总大小上限 */
    private static final long MAX_EXPANDED_BYTES = 50L * 1024 * 1024;

    /** 返回的明细条数上限 */
    private static final int MAX_MESSAGES = 50;

    private static final int COPY_BUFFER_SIZE = 8192;

    private static final String README_NAME = "README.md";
    private static final String ARTICLE_FOLDER = "articles/";
    private static final String NOTE_FOLDER = "notes/";

    /** 导出文件名允许的字符（Slug 不符合时回退为 id） */
    private static final Pattern SAFE_FILE_NAME = Pattern.compile("[A-Za-z0-9_-]{1,80}");

    /** ZIP 内需要跳过的系统目录 */
    private static final Set<String> IGNORED_SEGMENTS = Set.of("__MACOSX");

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogCategoryMapper categoryMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogNoteTagMapper noteTagMapper;
    private final ContentImportWriter importWriter;

    // ------------------------------------------------------------------
    // 导出
    // ------------------------------------------------------------------

    /**
     * 导出内容为 ZIP。
     *
     * @param userId 当前登录用户
     * @param admin  是否管理员（管理员导出全站文章 + 全部笔记）
     */
    @Transactional(readOnly = true)
    public ExportArchiveVO export(Long userId, boolean admin) {
        LocalDateTime now = LocalDateTime.now();
        List<BlogArticle> articles = admin
                ? articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                        .orderByDesc(BlogArticle::getUpdateTime)
                        .orderByDesc(BlogArticle::getId))
                : articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                        .eq(BlogArticle::getAuthorId, userId)
                        .orderByDesc(BlogArticle::getUpdateTime)
                        .orderByDesc(BlogArticle::getId));
        // BlogNote 没有作者字段，笔记只随管理员导出
        List<BlogNote> notes = admin
                ? noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                        .orderByDesc(BlogNote::getUpdateTime)
                        .orderByDesc(BlogNote::getId))
                : List.of();

        Map<Long, String> categoryNames = categoryNames();
        List<ExportArticleVO> articleVOs = articles.stream()
                .map(article -> toExportArticle(article, categoryNames))
                .toList();
        List<ExportNoteVO> noteVOs = notes.stream()
                .map(note -> toExportNote(note, categoryNames))
                .toList();

        ExportArchiveVO archive = new ExportArchiveVO();
        archive.setFileName("noframe-export-" + now.format(FILE_TIME_FORMAT) + ".zip");
        archive.setContent(buildZip(articleVOs, noteVOs, admin, now));
        return archive;
    }

    private byte[] buildZip(List<ExportArticleVO> articles, List<ExportNoteVO> notes,
                            boolean admin, LocalDateTime now) {
        Set<String> usedNames = new HashSet<>();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(output, StandardCharsets.UTF_8)) {
            writeEntry(zip, README_NAME, buildReadme(articles.size(), notes.size(), admin, now));
            for (ExportArticleVO article : articles) {
                String baseName = exportBaseName(article.getSlug(), article.getId());
                String name = uniqueEntryName(usedNames, ARTICLE_FOLDER, baseName, article.getId());
                writeEntry(zip, ARTICLE_FOLDER + name + ".md", renderArticle(article));
            }
            for (ExportNoteVO note : notes) {
                String baseName = exportBaseName(note.getSlug(), note.getId());
                String name = uniqueEntryName(usedNames, NOTE_FOLDER, baseName, note.getId());
                writeEntry(zip, NOTE_FOLDER + name + ".md", renderNote(note));
            }
        } catch (IOException exception) {
            log.warn("内容导出打包失败：{}", exception.getMessage());
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "内容导出失败，请稍后再试");
        }
        return output.toByteArray();
    }

    private void writeEntry(ZipOutputStream zip, String name, String content) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    /**
     * 导出文件名：Slug 仅允许 [a-zA-Z0-9-_]，不符合时回退为文章 / 笔记 id。
     */
    private String exportBaseName(String slug, Long id) {
        String value = slug == null ? "" : slug.trim();
        if (SAFE_FILE_NAME.matcher(value).matches()) {
            return value;
        }
        return id == null ? "content" : String.valueOf(id);
    }

    /**
     * 同一目录下重名时追加 id 与序号，保证 ZIP 内路径唯一。
     */
    private String uniqueEntryName(Set<String> usedNames, String folder, String baseName, Long id) {
        String candidate = baseName;
        int attempt = 0;
        while (!usedNames.add(folder + candidate)) {
            attempt++;
            if (attempt > 10) {
                candidate = baseName + "-" + Long.toHexString(System.nanoTime());
            } else {
                candidate = baseName + "-" + (id == null ? attempt : id) + (attempt > 1 ? "-" + attempt : "");
            }
        }
        return candidate;
    }

    private String renderArticle(ExportArticleVO article) {
        List<String> lines = new ArrayList<>();
        lines.add("title: " + MarkdownFrontMatter.scalar(article.getTitle()));
        if (StringUtils.hasText(article.getSubtitle())) {
            lines.add("subtitle: " + MarkdownFrontMatter.scalar(article.getSubtitle()));
        }
        lines.add("slug: " + MarkdownFrontMatter.scalar(article.getSlug()));
        lines.add("status: " + (article.getStatus() == null ? 0 : article.getStatus()));
        lines.add("reviewStatus: " + (article.getReviewStatus() == null ? 0 : article.getReviewStatus()));
        lines.add("category: " + MarkdownFrontMatter.scalar(article.getCategoryName()));
        lines.addAll(tagLines(article.getTags()));
        lines.add("publishTime: " + MarkdownFrontMatter.scalar(formatTime(article.getPublishTime())));
        lines.add("createTime: " + MarkdownFrontMatter.scalar(formatTime(article.getCreateTime())));
        lines.add("updateTime: " + MarkdownFrontMatter.scalar(formatTime(article.getUpdateTime())));
        if (StringUtils.hasText(article.getCover())) {
            lines.add("cover: " + MarkdownFrontMatter.scalar(article.getCover()));
        }
        lines.add("summary: " + MarkdownFrontMatter.scalar(article.getSummary()));
        return MarkdownFrontMatter.write(lines, article.getContent());
    }

    private String renderNote(ExportNoteVO note) {
        List<String> lines = new ArrayList<>();
        lines.add("title: " + MarkdownFrontMatter.scalar(note.getTitle()));
        lines.add("slug: " + MarkdownFrontMatter.scalar(note.getSlug()));
        lines.add("status: " + (note.getStatus() == null ? 0 : note.getStatus()));
        lines.add("category: " + MarkdownFrontMatter.scalar(note.getCategoryName()));
        lines.addAll(tagLines(note.getTags()));
        lines.add("publishTime: " + MarkdownFrontMatter.scalar(formatTime(note.getPublishTime())));
        lines.add("createTime: " + MarkdownFrontMatter.scalar(formatTime(note.getCreateTime())));
        lines.add("updateTime: " + MarkdownFrontMatter.scalar(formatTime(note.getUpdateTime())));
        lines.add("summary: " + MarkdownFrontMatter.scalar(note.getSummary()));
        return MarkdownFrontMatter.write(lines, note.getContent());
    }

    private List<String> tagLines(List<String> tags) {
        List<String> lines = new ArrayList<>();
        if (tags == null || tags.isEmpty()) {
            lines.add("tags: []");
            return lines;
        }
        lines.add("tags:");
        for (String tag : tags) {
            lines.add("  - " + MarkdownFrontMatter.scalar(tag));
        }
        return lines;
    }

    private String buildReadme(int articleCount, int noteCount, boolean admin, LocalDateTime now) {
        StringBuilder builder = new StringBuilder();
        builder.append("# NOFRAME 内容导出\n\n");
        builder.append("- 导出时间：").append(TIME_FORMAT.format(now)).append('\n');
        builder.append("- 导出范围：").append(admin ? "全站内容（管理员导出，含全部作者的草稿与已发布内容）" : "本人文章")
                .append('\n');
        builder.append("- 文章数量：").append(articleCount).append('\n');
        builder.append("- 笔记数量：").append(noteCount).append('\n');
        builder.append('\n');
        builder.append("## 目录结构\n\n");
        builder.append("```\n");
        builder.append(README_NAME).append("            本说明文件\n");
        builder.append(ARTICLE_FOLDER).append("<slug>.md   文章（YAML frontmatter + Markdown 正文）\n");
        builder.append(NOTE_FOLDER).append("<slug>.md      笔记（YAML frontmatter + Markdown 正文）\n");
        builder.append("```\n\n");
        builder.append("## Frontmatter 字段\n\n");
        builder.append("| 字段 | 说明 |\n");
        builder.append("| --- | --- |\n");
        builder.append("| title | 标题 |\n");
        builder.append("| subtitle | 副标题（为空时不输出） |\n");
        builder.append("| slug | 文章 / 笔记 URL Slug |\n");
        builder.append("| status | 0 草稿，1 已发布，2 已下线，3 预约发布（笔记仅 0 / 1） |\n");
        builder.append("| reviewStatus | 文章审核状态：0 未提交，1 待审核，2 已通过，3 已拒绝 |\n");
        builder.append("| category | 分类名称，未分类为空 |\n");
        builder.append("| tags | 标签名称列表 |\n");
        builder.append("| publishTime / createTime / updateTime | 发布时间 / 创建时间 / 更新时间 |\n");
        builder.append("| cover | 封面图地址（为空时不输出） |\n");
        builder.append("| summary | 摘要 |\n");
        builder.append('\n');
        builder.append("## 重新导入\n\n");
        builder.append("在创作中心「内容迁移」上传本压缩包（或包含 `.md` 文件的 Obsidian 仓库压缩包），")
                .append("系统会把 Markdown 解析为草稿。\n");
        builder.append("`![[图片.png]]` 这类附件引用不会上传，导入时替换为文字提示；")
                .append("`[[双链]]` 原样保留。\n");
        return builder.toString();
    }

    private Map<Long, String> categoryNames() {
        Map<Long, String> names = new HashMap<>();
        for (BlogCategory category : categoryMapper.selectList(null)) {
            names.put(category.getId(), category.getName());
        }
        return names;
    }

    private ExportArticleVO toExportArticle(BlogArticle article, Map<Long, String> categoryNames) {
        ExportArticleVO vo = new ExportArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setSubtitle(article.getSubtitle());
        vo.setSlug(article.getSlug());
        vo.setStatus(article.getStatus());
        vo.setReviewStatus(article.getReviewStatus());
        vo.setCategoryName(categoryName(article.getCategoryId(), categoryNames));
        vo.setTags(tagNames(articleTagMapper.selectTagsByArticleId(article.getId())));
        vo.setPublishTime(article.getPublishTime());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
        vo.setCover(article.getCover());
        vo.setSummary(article.getSummary());
        vo.setContent(article.getContent());
        return vo;
    }

    private ExportNoteVO toExportNote(BlogNote note, Map<Long, String> categoryNames) {
        ExportNoteVO vo = new ExportNoteVO();
        vo.setId(note.getId());
        vo.setTitle(note.getTitle());
        vo.setSlug(note.getSlug());
        vo.setStatus(note.getStatus());
        vo.setCategoryName(categoryName(note.getCategoryId(), categoryNames));
        vo.setTags(tagNames(noteTagMapper.selectTagsByNoteId(note.getId())));
        vo.setPublishTime(note.getPublishTime());
        vo.setCreateTime(note.getCreateTime());
        vo.setUpdateTime(note.getUpdateTime());
        vo.setSummary(note.getSummary());
        vo.setContent(note.getContent());
        return vo;
    }

    private String categoryName(Long categoryId, Map<Long, String> categoryNames) {
        if (categoryId == null) {
            return "";
        }
        return categoryNames.getOrDefault(categoryId, "");
    }

    private List<String> tagNames(List<BlogTag> tags) {
        if (tags == null || tags.isEmpty()) {
            return List.of();
        }
        return tags.stream().map(BlogTag::getName).filter(StringUtils::hasText).toList();
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : TIME_FORMAT.format(time);
    }

    // ------------------------------------------------------------------
    // 导入
    // ------------------------------------------------------------------

    /**
     * 导入 Obsidian 仓库 ZIP：解析其中的 Markdown 并创建草稿。
     *
     * @param file   上传的 ZIP 压缩包
     * @param target 导入目标，{@code ARTICLE}（默认）或 {@code NOTE}（仅管理员）
     * @param userId 当前登录用户
     * @param admin  是否管理员
     */
    public ImportResultVO importObsidian(MultipartFile file, String target, Long userId, boolean admin) {
        String importTarget = normalizeTarget(target);
        if (TARGET_NOTE.equals(importTarget) && !admin) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有管理员可以导入为笔记");
        }
        validateUpload(file);

        ArchiveScan scan = new ArchiveScan();
        scanArchive(file, scan);
        if (scan.total == 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "压缩包内没有可导入的 Markdown 文件");
        }

        int imported = 0;
        int failed = 0;
        int skippedAttachments = 0;
        for (ImportedContent item : scan.items) {
            try {
                if (TARGET_NOTE.equals(importTarget)) {
                    importWriter.createDraftNote(item);
                } else {
                    importWriter.createDraftArticle(item, userId);
                }
                imported++;
                skippedAttachments += item.skippedAttachments();
            } catch (Exception exception) {
                failed++;
                addMessage(scan.messages, item.fileName() + "：创建失败（" + failureReason(exception) + "）");
                log.warn("内容导入失败，file={}，原因：{}", item.fileName(), exception.getMessage());
            }
        }

        ImportResultVO result = new ImportResultVO();
        result.setTotal(scan.total);
        result.setImported(imported);
        result.setSkipped(scan.skipped);
        result.setFailed(failed);
        result.setSkippedAttachments(skippedAttachments);
        result.setMessages(scan.messages);
        return result;
    }

    private String normalizeTarget(String target) {
        String value = target == null ? "" : target.trim().toUpperCase(Locale.ROOT);
        if (value.isEmpty()) {
            return TARGET_ARTICLE;
        }
        if (TARGET_ARTICLE.equals(value) || TARGET_NOTE.equals(value)) {
            return value;
        }
        throw new BusinessException(ResultCode.BAD_REQUEST, "导入目标只能是 ARTICLE 或 NOTE");
    }

    private void validateUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请上传 ZIP 压缩包");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "压缩包不能超过 20MB");
        }
    }

    /**
     * 流式扫描 ZIP：过滤路径、限制体积、解析 Markdown，结果写入 {@code scan}。
     */
    private void scanArchive(MultipartFile file, ArchiveScan scan) {
        byte[] chunk = new byte[COPY_BUFFER_SIZE];
        int entries = 0;
        int markdownFiles = 0;
        try (ZipInputStream archive = new ZipInputStream(
                new BufferedInputStream(file.getInputStream()), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                entries++;
                if (entries > MAX_ZIP_ENTRIES) {
                    addMessage(scan.messages, "压缩包条目超过 " + MAX_ZIP_ENTRIES + " 个，其余条目已跳过");
                    break;
                }
                if (entry.isDirectory()) {
                    archive.closeEntry();
                    continue;
                }
                String name = normalizeEntryName(entry.getName());
                if (!name.toLowerCase(Locale.ROOT).endsWith(".md")) {
                    // 只处理 Markdown，图片等附件既不解压上传也不解析
                    archive.closeEntry();
                    continue;
                }
                scan.total++;
                String skipReason = skipReason(name, markdownFiles);
                EntryRead read = readEntry(archive, scan, chunk, skipReason == null);
                if (read.limitReached()) {
                    addMessage(scan.messages, "解压内容超过 " + (MAX_EXPANDED_BYTES / (1024 * 1024))
                            + "MB 上限，其余文件已跳过");
                    break;
                }
                if (skipReason != null) {
                    scan.skipped++;
                    addMessage(scan.messages, name + "：已跳过（" + skipReason + "）");
                    continue;
                }
                if (read.tooLarge()) {
                    scan.skipped++;
                    addMessage(scan.messages, name + "：已跳过（单个文件超过 2MB）");
                    continue;
                }
                markdownFiles++;
                String markdown = new String(read.content() == null ? new byte[0] : read.content(),
                        StandardCharsets.UTF_8);
                ObsidianMarkdownParser.ParsedMarkdown parsed = ObsidianMarkdownParser.parse(name, markdown);
                if (!StringUtils.hasText(parsed.content())) {
                    scan.skipped++;
                    addMessage(scan.messages, name + "：已跳过（正文为空）");
                    continue;
                }
                scan.items.add(new ImportedContent(name, parsed.title(), parsed.slugBase(),
                        parsed.summary(), parsed.content(), parsed.skippedAttachments()));
            }
        } catch (IOException | IllegalArgumentException exception) {
            log.warn("内容导入读取压缩包失败：{}", exception.getMessage());
            if (scan.items.isEmpty()) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "压缩包解析失败，请确认上传的是 ZIP 文件");
            }
            addMessage(scan.messages, "压缩包读取中断，仅导入前面解析成功的内容");
        }
    }

    /**
     * 读完当前 ZIP 条目：{@code buffer} 为 false 时只统计体积并丢弃内容（用于需要跳过的文件）。
     */
    private EntryRead readEntry(ZipInputStream archive, ArchiveScan scan, byte[] chunk, boolean buffer)
            throws IOException {
        ByteArrayOutputStream output = buffer ? new ByteArrayOutputStream() : null;
        long size = 0L;
        boolean tooLarge = false;
        int read;
        while ((read = archive.read(chunk)) != -1) {
            size += read;
            scan.expandedBytes += read;
            if (scan.expandedBytes > MAX_EXPANDED_BYTES) {
                return new EntryRead(null, tooLarge, true);
            }
            if (size > MAX_MARKDOWN_BYTES) {
                tooLarge = true;
                continue;
            }
            if (output != null) {
                output.write(chunk, 0, read);
            }
        }
        return new EntryRead(output == null ? null : output.toByteArray(), tooLarge, false);
    }

    /**
     * 返回跳过原因，可导入时返回 null。
     */
    private String skipReason(String name, int markdownFiles) {
        if (!StringUtils.hasText(name)) {
            return "文件名无效";
        }
        if (isUnsafePath(name)) {
            return "路径越级或为绝对路径";
        }
        if (isIgnoredPath(name)) {
            return "位于隐藏目录或系统目录";
        }
        if (markdownFiles >= MAX_MARKDOWN_FILES) {
            return "超过单次 " + MAX_MARKDOWN_FILES + " 个文件的上限";
        }
        return null;
    }

    private String normalizeEntryName(String name) {
        if (name == null) {
            return "";
        }
        return name.replace('\\', '/').trim();
    }

    /**
     * zip slip 防护：拒绝绝对路径、盘符路径与 `..` 目录。
     */
    private boolean isUnsafePath(String name) {
        if (name.startsWith("/") || name.indexOf('\0') >= 0 || name.matches("^[A-Za-z]:.*")) {
            return true;
        }
        for (String segment : name.split("/", -1)) {
            if ("..".equals(segment) || ".".equals(segment)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 跳过隐藏目录（`.obsidian`、`.trash`、`.git` 等）与系统目录（`__MACOSX`）。
     */
    private boolean isIgnoredPath(String name) {
        for (String segment : name.split("/", -1)) {
            if (segment.isEmpty()) {
                continue;
            }
            if (segment.startsWith(".")) {
                return true;
            }
            for (String ignored : IGNORED_SEGMENTS) {
                if (ignored.equalsIgnoreCase(segment)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void addMessage(List<String> messages, String message) {
        if (messages.size() < MAX_MESSAGES) {
            messages.add(message);
        }
    }

    private String failureReason(Exception exception) {
        if (exception instanceof BusinessException businessException
                && StringUtils.hasText(businessException.getMessage())) {
            return businessException.getMessage();
        }
        return "服务器内部错误";
    }

    /**
     * ZIP 扫描中间结果。
     */
    private static final class ArchiveScan {

        private final List<ImportedContent> items = new ArrayList<>();

        private final List<String> messages = new ArrayList<>();

        private int total;

        private int skipped;

        /** 已解压的总字节数，用于防 zip bomb */
        private long expandedBytes;
    }

    /**
     * 单个 ZIP 条目的读取结果。
     */
    private record EntryRead(byte[] content, boolean tooLarge, boolean limitReached) {
    }
}
