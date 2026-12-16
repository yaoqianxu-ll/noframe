package com.noframe.ai.util;

import com.noframe.common.exception.BusinessException;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * AI 技能包解析与安全校验。
 *
 * <p>Markdown 只读取 frontmatter 与正文；ZIP 采用流式解压，在写入任何目标文件前校验路径，
 * 并在读取过程中持续限制文件数、单文件大小、总展开大小和目录深度。</p>
 */
public final class AiSkillPackageParser {

    public static final String SKILL_FILE_NAME = "SKILL.md";
    public static final long MAX_PACKAGE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_EXPANDED_BYTES = 20L * 1024 * 1024;
    public static final long MAX_SKILL_MARKDOWN_BYTES = 256L * 1024;
    public static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    public static final int MAX_ARCHIVE_ENTRIES = 200;
    public static final int MAX_ARCHIVE_DEPTH = 8;
    public static final int MAX_DESCRIPTION_CHARS = 500;
    public static final int MAX_METADATA_ITEMS = 24;
    public static final int MAX_METADATA_ITEM_CHARS = 64;

    private static final Pattern SKILL_NAME_PATTERN = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");
    private static final Pattern WINDOWS_ABSOLUTE_PATH = Pattern.compile("^[a-zA-Z]:.*");
    private static final int COPY_BUFFER_SIZE = 8192;
    private static final int MAX_FRONTMATTER_CHARS = 64 * 1024;

    private AiSkillPackageParser() {
    }

    public record ParsedSkill(
            String name,
            String description,
            String content,
            List<String> aliases,
            List<String> keywords,
            boolean retrievalEnabled
    ) {
        public ParsedSkill {
            aliases = aliases == null ? List.of() : List.copyOf(aliases);
            keywords = keywords == null ? List.of() : List.copyOf(keywords);
        }
    }

    public static ParsedSkill parseSkillMarkdown(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new BusinessException("SKILL.md 不能为空");
        }
        if (bytes.length > MAX_SKILL_MARKDOWN_BYTES) {
            throw new BusinessException("SKILL.md 超过大小限制");
        }
        String markdown = decodeUtf8(bytes);
        if (!markdown.isEmpty() && markdown.charAt(0) == '\uFEFF') {
            markdown = markdown.substring(1);
        }
        markdown = markdown.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = markdown.split("\n", -1);
        if (lines.length < 3 || !"---".equals(lines[0].trim())) {
            throw new BusinessException("SKILL.md 缺少 YAML 元数据");
        }
        int closingLine = -1;
        for (int index = 1; index < lines.length; index++) {
            if ("---".equals(lines[index].trim())) {
                closingLine = index;
                break;
            }
        }
        if (closingLine < 0) {
            throw new BusinessException("SKILL.md 缺少完整的 YAML 元数据");
        }

        String frontmatter = String.join("\n", java.util.Arrays.copyOfRange(lines, 1, closingLine));
        if (frontmatter.length() > MAX_FRONTMATTER_CHARS) {
            throw new BusinessException("SKILL.md 元数据超过大小限制");
        }
        Object parsedMetadata;
        try {
            LoaderOptions options = new LoaderOptions();
            options.setAllowDuplicateKeys(false);
            options.setMaxAliasesForCollections(20);
            options.setCodePointLimit(MAX_FRONTMATTER_CHARS);
            parsedMetadata = new Yaml(new SafeConstructor(options)).load(frontmatter);
        } catch (RuntimeException exception) {
            throw new BusinessException("SKILL.md 的 YAML 元数据格式不正确");
        }
        if (!(parsedMetadata instanceof Map<?, ?> metadata)) {
            throw new BusinessException("SKILL.md 的 YAML 元数据格式不正确");
        }

        String name = scalar(metadata.get("name")).trim();
        validateSkillName(name);
        String description = scalar(metadata.get("description")).trim();
        if (description.isBlank() || description.length() > MAX_DESCRIPTION_CHARS) {
            throw new BusinessException("技能描述不能为空且不能超过 500 字");
        }
        String content = String.join("\n", java.util.Arrays.copyOfRange(lines, closingLine + 1, lines.length)).trim();
        if (content.isBlank()) {
            throw new BusinessException("技能内容不能为空");
        }

        List<String> aliases = metadataValues(metadata.get("aliases"), "aliases");
        if (aliases.isEmpty()) {
            aliases = metadataValues(metadata.get("alias"), "alias");
        }
        List<String> keywords = new ArrayList<>();
        appendMetadataValues(keywords, metadata.get("keywords"), "keywords");
        appendMetadataValues(keywords, metadata.get("keyword"), "keyword");
        appendMetadataValues(keywords, metadata.get("tags"), "tags");
        appendMetadataValues(keywords, metadata.get("tag"), "tag");
        boolean retrievalEnabled = metadataBoolean(metadata, "retrieval", "useRag", "use_rag");
        return new ParsedSkill(name, description, content, aliases,
                normalizeValues(keywords, "keywords"), retrievalEnabled);
    }

    public static String validateSkillName(String skillName) {
        String normalized = skillName == null ? "" : skillName.trim();
        if (!SKILL_NAME_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException("技能名称仅支持小写字母、数字、下划线和连字符，最长 64 位");
        }
        return normalized;
    }

    public static boolean isZip(byte[] content) {
        return content != null && content.length >= 4
                && content[0] == 'P' && content[1] == 'K'
                && (content[2] == 3 || content[2] == 5 || content[2] == 7)
                && (content[3] == 4 || content[3] == 6 || content[3] == 8);
    }

    /**
     * 校验已落盘目录：拒绝符号链接、特殊文件以及超过配额的内容。
     */
    public static void validateTree(Path root) {
        if (root == null || Files.isSymbolicLink(root)
                || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) {
            throw new BusinessException("技能目录无效");
        }
        int[] files = {0};
        long[] totalBytes = {0L};
        try {
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                    if (Files.isSymbolicLink(directory) || !attributes.isDirectory()) {
                        throw new BusinessException("技能包包含不支持的目录类型");
                    }
                    if (root.relativize(directory).getNameCount() > MAX_ARCHIVE_DEPTH) {
                        throw new BusinessException("技能包目录层级过深");
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    if (Files.isSymbolicLink(file) || !attributes.isRegularFile()) {
                        throw new BusinessException("技能包包含不支持的链接或文件类型");
                    }
                    if (root.relativize(file).getNameCount() > MAX_ARCHIVE_DEPTH) {
                        throw new BusinessException("技能包目录层级过深");
                    }
                    files[0]++;
                    totalBytes[0] += attributes.size();
                    if (files[0] > MAX_ARCHIVE_ENTRIES) {
                        throw new BusinessException("技能包文件数量超过限制");
                    }
                    if (attributes.size() > MAX_FILE_BYTES || totalBytes[0] > MAX_EXPANDED_BYTES) {
                        throw new BusinessException("技能包内容超过大小限制");
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new BusinessException("技能包目录读取失败");
        }
    }

    /**
     * 将 ZIP 安全解压到已创建的私有暂存目录。
     */
    public static void extractZip(byte[] packageBytes, Path destination) {
        if (packageBytes == null || packageBytes.length == 0) {
            throw new BusinessException("ZIP 技能包为空");
        }
        if (!Files.isDirectory(destination, LinkOption.NOFOLLOW_LINKS)
                || Files.isSymbolicLink(destination)) {
            throw new BusinessException("技能暂存目录无效");
        }
        Set<Path> seenPaths = new LinkedHashSet<>();
        int entries = 0;
        long expandedBytes = 0L;
        byte[] buffer = new byte[COPY_BUFFER_SIZE];
        try (ZipInputStream archive = new ZipInputStream(
                new ByteArrayInputStream(packageBytes), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = archive.getNextEntry()) != null) {
                entries++;
                if (entries > MAX_ARCHIVE_ENTRIES) {
                    throw new BusinessException("ZIP 文件数量超过限制");
                }
                Path target = archiveTarget(destination, entry.getName());
                if (!seenPaths.add(target)) {
                    throw new BusinessException("ZIP 包含重复路径");
                }
                if (entry.isDirectory()) {
                    ensureDirectoryChain(destination, target);
                    archive.closeEntry();
                    continue;
                }
                if (entry.getSize() > MAX_FILE_BYTES) {
                    throw new BusinessException("ZIP 内单个文件超过大小限制");
                }
                ensureDirectoryChain(destination, target.getParent());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                    throw new BusinessException("ZIP 包含重复路径");
                }
                long fileBytes = 0L;
                try (OutputStream output = Files.newOutputStream(
                        target, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)) {
                    int read;
                    while ((read = archive.read(buffer)) != -1) {
                        fileBytes += read;
                        expandedBytes += read;
                        if (fileBytes > MAX_FILE_BYTES || expandedBytes > MAX_EXPANDED_BYTES) {
                            throw new BusinessException("ZIP 解压内容超过大小限制");
                        }
                        output.write(buffer, 0, read);
                    }
                }
                setOwnerOnlyFilePermissions(target);
                archive.closeEntry();
            }
        } catch (BusinessException exception) {
            throw exception;
        } catch (IOException | IllegalArgumentException exception) {
            throw new BusinessException("ZIP 技能包解析失败");
        }
        if (entries == 0) {
            throw new BusinessException("ZIP 技能包为空");
        }
    }

    private static Path archiveTarget(Path root, String entryName) {
        if (entryName == null || entryName.isBlank() || entryName.indexOf('\0') >= 0
                || entryName.startsWith("/") || entryName.startsWith("\\")
                || entryName.contains("\\")
                || WINDOWS_ABSOLUTE_PATH.matcher(entryName).matches()) {
            throw new BusinessException("ZIP 包含非法路径");
        }
        String relativeName = entryName.endsWith("/")
                ? entryName.substring(0, entryName.length() - 1) : entryName;
        if (relativeName.isBlank()) {
            throw new BusinessException("ZIP 包含非法路径");
        }
        String[] segments = relativeName.split("/", -1);
        if (segments.length > MAX_ARCHIVE_DEPTH) {
            throw new BusinessException("ZIP 包含过深路径");
        }
        for (String segment : segments) {
            if (segment.isBlank() || ".".equals(segment) || "..".equals(segment)) {
                throw new BusinessException("ZIP 包含越界路径");
            }
        }
        Path target = root;
        for (String segment : segments) {
            target = target.resolve(segment);
        }
        target = target.normalize();
        if (!target.startsWith(root) || target.equals(root)) {
            throw new BusinessException("ZIP 包含越界路径");
        }
        return target;
    }

    private static void ensureDirectoryChain(Path root, Path directory) throws IOException {
        if (directory == null || !directory.startsWith(root)) {
            throw new BusinessException("ZIP 包含越界路径");
        }
        Path current = root;
        for (Path segment : root.relativize(directory)) {
            current = current.resolve(segment);
            if (Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
                if (Files.isSymbolicLink(current)
                        || !Files.isDirectory(current, LinkOption.NOFOLLOW_LINKS)) {
                    throw new BusinessException("ZIP 包含重复或冲突路径");
                }
            } else {
                Files.createDirectory(current);
                setOwnerOnlyDirectoryPermissions(current);
            }
        }
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException exception) {
            throw new BusinessException("SKILL.md 必须是有效的 UTF-8 文本");
        }
    }

    private static String scalar(Object value) {
        if (value instanceof String text) {
            return text;
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        return "";
    }

    private static List<String> metadataValues(Object value, String fieldName) {
        List<String> values = new ArrayList<>();
        appendMetadataValues(values, value, fieldName);
        return normalizeValues(values, fieldName);
    }

    private static void appendMetadataValues(List<String> target, Object value, String fieldName) {
        if (value == null) {
            return;
        }
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                appendScalarMetadata(target, item, fieldName);
            }
            return;
        }
        if (value instanceof String text) {
            for (String part : text.split("[,，\\n]")) {
                String normalized = part.trim().toLowerCase(Locale.ROOT);
                if (!normalized.isBlank()) {
                    target.add(normalized);
                }
            }
            return;
        }
        appendScalarMetadata(target, value, fieldName);
    }

    private static void appendScalarMetadata(List<String> target, Object value, String fieldName) {
        if (value instanceof String || value instanceof Number || value instanceof Boolean) {
            String normalized = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
            if (!normalized.isBlank()) {
                target.add(normalized);
            }
            return;
        }
        throw new BusinessException("技能 " + fieldName + " 元数据格式不正确");
    }

    private static List<String> normalizeValues(List<String> values, String fieldName) {
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String value : values) {
            if (value.length() > MAX_METADATA_ITEM_CHARS) {
                throw new BusinessException("技能 " + fieldName + " 单项不能超过 64 个字符");
            }
            unique.add(value);
            if (unique.size() > MAX_METADATA_ITEMS) {
                throw new BusinessException("技能 " + fieldName + " 数量不能超过 24 个");
            }
        }
        return List.copyOf(unique);
    }

    private static boolean metadataBoolean(Map<?, ?> metadata, String... keys) {
        for (String key : keys) {
            Object value = metadata.get(key);
            if (value == null) {
                continue;
            }
            if (value instanceof Boolean bool) {
                return bool;
            }
            String text = String.valueOf(value).trim().toLowerCase(Locale.ROOT);
            if ("true".equals(text) || "1".equals(text) || "yes".equals(text) || "on".equals(text)) {
                return true;
            }
            if ("false".equals(text) || "0".equals(text) || "no".equals(text) || "off".equals(text)) {
                return false;
            }
            throw new BusinessException("技能 retrieval 元数据格式不正确");
        }
        return false;
    }

    private static void setOwnerOnlyDirectoryPermissions(Path directory) {
        try {
            Files.setPosixFilePermissions(directory, PosixFilePermissions.fromString("rwx------"));
        } catch (UnsupportedOperationException | IOException ignored) {
            // 非 POSIX 文件系统仍由应用层隔离保护。
        }
    }

    private static void setOwnerOnlyFilePermissions(Path file) {
        try {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        } catch (UnsupportedOperationException | IOException ignored) {
            // 非 POSIX 文件系统仍由应用层隔离保护。
        }
    }
}
