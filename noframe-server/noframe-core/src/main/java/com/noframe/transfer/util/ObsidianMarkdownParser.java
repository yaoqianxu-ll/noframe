package com.noframe.transfer.util;

import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obsidian 仓库 Markdown 解析：标题 / 摘要兜底、附件引用处理、文件名转 Slug。
 *
 * <p>只做纯文本处理，不访问数据库与文件系统，便于复用与单元测试。</p>
 */
public final class ObsidianMarkdownParser {

    /** 标题最大长度（与 blog_article.title / blog_note.title 长度一致） */
    public static final int MAX_TITLE_CHARS = 200;

    /** 摘要兜底字数 */
    private static final int MAX_SUMMARY_CHARS = 200;

    /** 摘要最大长度（与 blog_article.summary / blog_note.summary 长度一致） */
    private static final int MAX_SUMMARY_TOTAL_CHARS = 500;

    /** Slug 最大长度 */
    private static final int MAX_SLUG_CHARS = 80;

    /** 无法从文件名提取 ASCII Slug 时的默认值 */
    private static final String DEFAULT_SLUG = "imported";

    private static final Pattern SLUG_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    private static final Pattern ATTACHMENT_EMBED = Pattern.compile("!\\[\\[([^\\[\\]\\n]+)]]");
    private static final Pattern WIKI_LINK = Pattern.compile("\\[\\[([^\\[\\]\\n]+)]]");
    private static final Pattern MARKDOWN_LINK = Pattern.compile("!?\\[([^\\[\\]\\n]*)]\\(([^()\\n]*)\\)");
    private static final Pattern HEADING_LINE = Pattern.compile("^\\s{0,3}#{1,6}\\s+(.+?)\\s*#*\\s*$");
    private static final Pattern CODE_FENCE = Pattern.compile("^\\s*(?:```|~~~).*$");
    private static final Pattern BLOCK_PREFIX = Pattern.compile("^\\s*(?:>\\s*|#{1,6}\\s+|[-*+]\\s+|\\d+\\.\\s+)+");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>\\n]{0,200}>");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    private ObsidianMarkdownParser() {
    }

    /**
     * 解析结果。
     *
     * @param title              标题（frontmatter → 正文一级标题 → 文件名）
     * @param slugBase           不含唯一后缀的基础 Slug
     * @param summary            摘要（frontmatter summary / description → 正文前 200 字纯文本）
     * @param content            去掉 frontmatter 的正文，附件引用已替换为文字提示
     * @param skippedAttachments 被替换为文字提示的附件引用数量
     */
    public record ParsedMarkdown(String title, String slugBase, String summary, String content,
                                 int skippedAttachments) {
    }

    /**
     * 解析单个 Markdown 文件。
     */
    public static ParsedMarkdown parse(String fileName, String markdown) {
        String text = markdown == null ? "" : markdown;
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        text = text.replace("\r\n", "\n").replace('\r', '\n');

        MarkdownFrontMatter.Parsed frontMatter = MarkdownFrontMatter.parse(text);

        // Obsidian 的 ![[image.png]] 属于附件引用，本次导入不上传图片，替换为文字提示
        Matcher embed = ATTACHMENT_EMBED.matcher(frontMatter.content());
        StringBuilder replaced = new StringBuilder();
        int attachments = 0;
        while (embed.find()) {
            String target = attachmentTarget(embed.group(1));
            embed.appendReplacement(replaced, Matcher.quoteReplacement("[附件未导入：" + target + "]"));
            attachments++;
        }
        embed.appendTail(replaced);
        String content = replaced.toString();

        String title = singleLine(frontMatter.first("title"));
        if (!StringUtils.hasText(title)) {
            title = firstHeading(content);
        }
        if (!StringUtils.hasText(title)) {
            title = singleLine(fileBase(fileName));
        }
        if (!StringUtils.hasText(title)) {
            title = "未命名内容";
        }
        title = truncate(title, MAX_TITLE_CHARS);

        String summary = singleLine(frontMatter.first("summary"));
        if (!StringUtils.hasText(summary)) {
            summary = singleLine(frontMatter.first("description"));
        }
        if (!StringUtils.hasText(summary)) {
            summary = plainTextSummary(content, MAX_SUMMARY_CHARS);
        }
        summary = truncate(summary, MAX_SUMMARY_TOTAL_CHARS);

        return new ParsedMarkdown(title, slugBase(frontMatter.first("slug"), fileName),
                summary, content, attachments);
    }

    /**
     * 文件名（去掉目录与 .md 后缀）。
     */
    public static String fileBase(String fileName) {
        if (fileName == null) {
            return "";
        }
        String name = fileName.replace('\\', '/').trim();
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.toLowerCase(Locale.ROOT).endsWith(".md")) {
            name = name.substring(0, name.length() - 3);
        }
        return name.trim();
    }

    /**
     * 文本转 Slug：只保留小写字母、数字与中划线。
     */
    public static String slugify(String raw) {
        if (!StringUtils.hasText(raw)) {
            return DEFAULT_SLUG;
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-+", "")
                .replaceAll("-+$", "");
        if (text.isEmpty()) {
            return DEFAULT_SLUG;
        }
        if (text.length() > MAX_SLUG_CHARS) {
            text = text.substring(0, MAX_SLUG_CHARS).replaceAll("-+$", "");
        }
        return text.isEmpty() ? DEFAULT_SLUG : text;
    }

    private static String slugBase(String frontMatterSlug, String fileName) {
        String provided = frontMatterSlug == null ? "" : frontMatterSlug.trim().toLowerCase(Locale.ROOT);
        if (SLUG_PATTERN.matcher(provided).matches()) {
            if (provided.length() > MAX_SLUG_CHARS) {
                provided = provided.substring(0, MAX_SLUG_CHARS).replaceAll("-+$", "");
            }
            if (StringUtils.hasText(provided)) {
                return provided;
            }
        }
        return slugify(fileBase(fileName));
    }

    private static String attachmentTarget(String raw) {
        String inner = raw == null ? "" : raw.trim();
        int pipe = inner.indexOf('|');
        if (pipe >= 0) {
            // ![[image.png|300]] 里的 300 是尺寸，不属于文件名
            inner = inner.substring(0, pipe).trim();
        }
        int hash = inner.indexOf('#');
        if (hash >= 0) {
            inner = inner.substring(0, hash).trim();
        }
        if (inner.isEmpty()) {
            inner = "附件";
        }
        return truncate(inner, 120);
    }

    private static String firstHeading(String content) {
        for (String line : content.split("\n", -1)) {
            Matcher matcher = HEADING_LINE.matcher(line);
            if (matcher.matches()) {
                return singleLine(matcher.group(1));
            }
        }
        return "";
    }

    /**
     * 正文前 N 个字符的纯文本，用于摘要兜底。
     */
    private static String plainTextSummary(String content, int limit) {
        StringBuilder builder = new StringBuilder();
        for (String rawLine : content.split("\n", -1)) {
            String trimmed = rawLine.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (CODE_FENCE.matcher(rawLine).matches() || trimmed.startsWith("|")) {
                continue;
            }
            String text = BLOCK_PREFIX.matcher(trimmed).replaceFirst("");
            text = stripInlineMarkdown(text);
            if (!StringUtils.hasText(text)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(text);
            if (builder.length() >= limit) {
                break;
            }
        }
        return truncate(builder.toString().trim(), limit);
    }

    private static String stripInlineMarkdown(String line) {
        String text = replaceWikiLinks(line);
        text = MARKDOWN_LINK.matcher(text).replaceAll("$1");
        text = HTML_TAG.matcher(text).replaceAll("");
        text = text.replace("**", "")
                .replace("__", "")
                .replace("~~", "")
                .replace("`", "")
                .replace("*", "");
        return MULTI_SPACE.matcher(text).replaceAll(" ").trim();
    }

    /**
     * Wiki 双链在摘要里降级为显示文字，正文中的 {@code [[双链]]} 原样保留。
     */
    private static String replaceWikiLinks(String line) {
        Matcher matcher = WIKI_LINK.matcher(line);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String inner = matcher.group(1);
            String[] parts = inner.split("\\|", 2);
            String target = parts[0].trim();
            int hash = target.indexOf('#');
            if (hash >= 0) {
                target = target.substring(0, hash).trim();
            }
            String alias = parts.length > 1 ? parts[1].trim() : "";
            String display = alias.isEmpty() ? target : alias;
            matcher.appendReplacement(builder, Matcher.quoteReplacement(display));
        }
        matcher.appendTail(builder);
        return builder.toString();
    }

    private static String singleLine(String value) {
        if (value == null) {
            return "";
        }
        String text = value.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
        return MULTI_SPACE.matcher(text).replaceAll(" ").trim();
    }

    private static String truncate(String value, int maxChars) {
        if (value == null) {
            return "";
        }
        String text = value.trim();
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars).trim();
    }
}
