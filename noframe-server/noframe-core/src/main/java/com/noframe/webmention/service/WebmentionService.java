package com.noframe.webmention.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.webmention.entity.BlogWebmention;
import com.noframe.webmention.mapper.BlogWebmentionMapper;
import com.noframe.webmention.vo.AdminWebmentionVO;
import com.noframe.webmention.vo.WebmentionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Webmention（IndieWeb）接收入口服务：校验 source / target、抓取来源页面完成验证与元数据解析，并提供前后台查询与审核。
 *
 * <p>验证与解析均为 best-effort：抓取失败或未命中 target 时落库为「已拒绝」，不抛异常（匹配不到文章除外）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebmentionService {

    private static final int MAX_URL_LENGTH = 1000;
    private static final int MAX_SOURCE_BYTES = 1024 * 1024;
    private static final int MAX_EXCERPT_LENGTH = 500;
    private static final int MAX_AUTHOR_NAME_LENGTH = 120;
    private static final int MAX_AUTHOR_URL_LENGTH = 500;
    private static final String DEFAULT_MENTION_TYPE = "mention";
    private static final String ARTICLE_PATH_PREFIX = "/journal/";

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(8);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /** 摘要 / 作者块的最大截取窗口，避免在超大页面上做全量正则 */
    private static final int BLOCK_WINDOW = 4000;

    /** 无闭合标签的 HTML 空元素 */
    private static final Set<String> VOID_TAGS = Set.of(
            "area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "source", "track", "wbr");

    private static final Pattern TAG_PATTERN = Pattern.compile("(?s)<[^>]*>");
    private static final Pattern TITLE_PATTERN = Pattern.compile("(?is)<title[^>]*>(.*?)</title>");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
    private static final Pattern HREF_PATTERN =
            Pattern.compile("(?i)\\bhref\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')");

    private final BlogWebmentionMapper webmentionMapper;
    private final BlogArticleMapper articleMapper;
    private final SiteUrlProvider siteUrlProvider;

    /**
     * 接收一条 Webmention：source / target 均为 http(s) 地址，target 必须能解析成本站已发布文章。
     *
     * <p>抓取来源页面（最长 8 秒）在事务外执行，避免长时间占用数据库连接。</p>
     */
    public void receive(String source, String target) {
        String sourceUrl = normalizeUrl(source, "source");
        String targetUrl = normalizeUrl(target, "target");
        BlogArticle article = resolveArticle(targetUrl);
        if (article == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "目标地址不是本站已发布的文章");
        }

        String html = fetchSource(sourceUrl);
        boolean verified = html != null && containsTarget(html, targetUrl);
        MentionMeta meta = verified ? parseMeta(html, sourceUrl) : MentionMeta.empty(sourceUrl);

        save(article.getId(), sourceUrl, targetUrl, verified, meta);
    }

    /**
     * 前台文章页：仅返回已验证（status = 1）的提及，按时间倒序。
     */
    public List<WebmentionVO> listByArticle(Long articleId) {
        List<BlogWebmention> list = webmentionMapper.selectList(new LambdaQueryWrapper<BlogWebmention>()
                .eq(BlogWebmention::getArticleId, articleId)
                .eq(BlogWebmention::getStatus, 1)
                .orderByDesc(BlogWebmention::getCreateTime)
                .orderByDesc(BlogWebmention::getId));
        return list.stream().map(this::toVO).toList();
    }

    /**
     * 后台分页查询：支持状态筛选与来源 URL 关键词检索，并补全文章标题。
     */
    public PageResult<AdminWebmentionVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogWebmention> wrapper = new LambdaQueryWrapper<BlogWebmention>()
                .orderByDesc(BlogWebmention::getCreateTime)
                .orderByDesc(BlogWebmention::getId);
        if (status != null) {
            wrapper.eq(BlogWebmention::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogWebmention::getSourceUrl, keyword.trim());
        }
        Page<BlogWebmention> result = webmentionMapper.selectPage(new Page<>(page, pageSize), wrapper);
        Map<Long, String> titles = articleTitles(result.getRecords());
        List<AdminWebmentionVO> records = result.getRecords().stream()
                .map(item -> toAdminVO(item, titles.get(item.getArticleId())))
                .toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 后台审核：1 通过展示 / 2 拒绝。
     */
    @Transactional
    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        webmentionMapper.update(null, new LambdaUpdateWrapper<BlogWebmention>()
                .eq(BlogWebmention::getId, id)
                .set(BlogWebmention::getStatus, status));
    }

    /**
     * 后台删除单条提及。
     */
    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        webmentionMapper.deleteById(id);
    }

    /* ---------------- 校验与解析 ---------------- */

    private String normalizeUrl(String raw, String field) {
        if (!StringUtils.hasText(raw)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 不能为空");
        }
        String url = raw.trim();
        if (url.length() > MAX_URL_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 长度不能超过 " + MAX_URL_LENGTH);
        }
        if (!isHttpUrl(url)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, field + " 必须是 http(s) 地址");
        }
        return url;
    }

    private boolean isHttpUrl(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            return uri.getHost() != null
                    && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 把 target 解析成本站已发布文章：域名（若有）须为本站域名，路径须为 /journal/{slug}。
     */
    private BlogArticle resolveArticle(String targetUrl) {
        URI uri;
        try {
            uri = URI.create(targetUrl);
        } catch (IllegalArgumentException e) {
            return null;
        }
        String host = uri.getHost();
        String siteHost = hostOf(siteUrlProvider.domain());
        if (StringUtils.hasText(host) && StringUtils.hasText(siteHost) && !siteHost.equalsIgnoreCase(host)) {
            return null;
        }
        String slug = slugFromPath(uri.getPath());
        if (slug == null) {
            return null;
        }
        List<BlogArticle> found = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug)
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .orderByDesc(BlogArticle::getId)
                .last("LIMIT 1"));
        return found.isEmpty() ? null : found.get(0);
    }

    private String slugFromPath(String path) {
        if (!StringUtils.hasText(path)) {
            return null;
        }
        String normalized = path.replaceAll("/+$", "");
        if (!normalized.startsWith(ARTICLE_PATH_PREFIX)) {
            return null;
        }
        String slug = normalized.substring(ARTICLE_PATH_PREFIX.length());
        if (!StringUtils.hasText(slug) || slug.contains("/")) {
            return null;
        }
        return slug;
    }

    private String hostOf(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        try {
            return URI.create(url.trim()).getHost();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 抓取来源页面正文（最多 1MB）；非 2xx 或异常时返回 null。
     */
    private String fetchSource(String sourceUrl) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(sourceUrl))
                    .timeout(REQUEST_TIMEOUT)
                    .header("User-Agent", "NOFRAME-Webmention/1.0")
                    .header("Accept", "text/html,application/xhtml+xml")
                    .GET()
                    .build();
            HttpResponse<InputStream> response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                response.body().close();
                log.debug("Webmention 来源页面返回非 2xx：source={}, status={}", sourceUrl, response.statusCode());
                return null;
            }
            try (InputStream in = response.body()) {
                return new String(in.readNBytes(MAX_SOURCE_BYTES), StandardCharsets.UTF_8);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.debug("Webmention 来源页面抓取失败：source={}, 原因={}", sourceUrl, e.getMessage());
            return null;
        }
    }

    /**
     * 验证：来源页面正文需原样包含 target（或去掉末尾 / 的 target）。
     */
    private boolean containsTarget(String html, String targetUrl) {
        if (html.contains(targetUrl)) {
            return true;
        }
        String withoutSlash = targetUrl.replaceAll("/+$", "");
        return !withoutSlash.equals(targetUrl) && html.contains(withoutSlash);
    }

    /**
     * best-effort 解析来源页面：提及类型、内容摘要、作者名与作者地址。
     */
    private MentionMeta parseMeta(String html, String sourceUrl) {
        String lower = html.toLowerCase(Locale.ROOT);
        String mentionType = DEFAULT_MENTION_TYPE;
        if (lower.contains("u-in-reply-to")) {
            mentionType = "reply";
        } else if (lower.contains("u-like-of")) {
            mentionType = "like";
        } else if (lower.contains("u-repost-of")) {
            mentionType = "repost";
        }

        String excerpt = firstBlockText(html, "e-content", "p-summary");
        if (!StringUtils.hasText(excerpt)) {
            excerpt = pageTitle(html);
        }

        String authorBlock = authorBlock(html);
        String authorName = firstBlockText(authorBlock, "p-name");
        String authorUrl = firstAttrValue(authorBlock, "u-url", HREF_PATTERN);
        String fallback = originOf(sourceUrl);
        if (!StringUtils.hasText(authorName)) {
            authorName = hostOf(sourceUrl) != null ? hostOf(sourceUrl) : fallback;
        }
        if (!StringUtils.hasText(authorUrl)) {
            authorUrl = fallback;
        }
        return new MentionMeta(
                mentionType,
                truncate(authorName, MAX_AUTHOR_NAME_LENGTH),
                truncate(absoluteOrRaw(sourceUrl, authorUrl), MAX_AUTHOR_URL_LENGTH),
                truncate(excerpt, MAX_EXCERPT_LENGTH));
    }

    /**
     * 依次尝试若干 class token，返回首个命中的元素块去标签文本。
     */
    private String firstBlockText(String html, String... classTokens) {
        if (!StringUtils.hasText(html)) {
            return null;
        }
        for (String token : classTokens) {
            int idx = html.indexOf(token);
            if (idx < 0) {
                continue;
            }
            String text = cleanText(stripTags(elementAt(html, idx)));
            if (StringUtils.hasText(text)) {
                return text;
            }
        }
        return null;
    }

    /**
     * 命中位置所属元素的 outerHTML（best-effort 标签配对，闭合标签缺失时退回有限窗口）。
     */
    private String elementAt(String html, int index) {
        int openStart = html.lastIndexOf('<', index);
        if (openStart < 0) {
            return html;
        }
        int openEnd = html.indexOf('>', index);
        if (openEnd < 0) {
            return html.substring(openStart);
        }
        String startTag = html.substring(openStart, openEnd + 1);
        String tagName = tagNameOf(startTag);
        if (tagName == null || startTag.endsWith("/>") || VOID_TAGS.contains(tagName.toLowerCase(Locale.ROOT))) {
            return startTag;
        }

        int depth = 1;
        int cursor = openEnd + 1;
        while (cursor < html.length()) {
            int nextOpen = indexOfTag(html, tagName, cursor, false);
            int nextClose = indexOfTag(html, tagName, cursor, true);
            if (nextClose < 0) {
                break;
            }
            if (nextOpen >= 0 && nextOpen < nextClose) {
                depth++;
                cursor = nextOpen + tagName.length() + 1;
                continue;
            }
            depth--;
            int closeEnd = html.indexOf('>', nextClose);
            cursor = closeEnd < 0 ? html.length() : closeEnd + 1;
            if (depth == 0) {
                return html.substring(openStart, cursor);
            }
        }
        // 找不到闭合标签：只取起始标签后的有限窗口，避免整页截取
        return html.substring(openStart, Math.min(html.length(), openEnd + 1 + BLOCK_WINDOW));
    }

    private String tagNameOf(String startTag) {
        int i = 1;
        while (i < startTag.length() && Character.isWhitespace(startTag.charAt(i))) {
            i++;
        }
        int start = i;
        while (i < startTag.length()) {
            char c = startTag.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '-' || c == ':' || c == '_') {
                i++;
            } else {
                break;
            }
        }
        return i == start ? null : startTag.substring(start, i);
    }

    /**
     * 查找指定标签的开 / 闭合位置：标签名后必须是空白、/ 或 >，避免 &lt;div 命中 &lt;divider。
     */
    private int indexOfTag(String html, String tagName, int from, boolean closing) {
        String prefix = closing ? "</" + tagName : "<" + tagName;
        int cursor = from;
        while (cursor >= 0 && cursor < html.length()) {
            int idx = indexOfIgnoreCase(html, prefix, cursor);
            if (idx < 0) {
                return -1;
            }
            int after = idx + prefix.length();
            if (after >= html.length()) {
                return -1;
            }
            char c = html.charAt(after);
            if (c == '>' || c == '/' || Character.isWhitespace(c)) {
                return idx;
            }
            cursor = idx + 1;
        }
        return -1;
    }

    private int indexOfIgnoreCase(String text, String needle, int from) {
        int max = text.length() - needle.length();
        for (int i = Math.max(0, from); i <= max; i++) {
            if (text.regionMatches(true, i, needle, 0, needle.length())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 作者信息优先取自 h-card / h-entry 块，找不到时退回整页。
     */
    private String authorBlock(String html) {
        for (String token : new String[]{"h-card", "h-entry"}) {
            int idx = html.indexOf(token);
            if (idx >= 0) {
                return elementAt(html, idx);
            }
        }
        return html;
    }

    private String firstAttrValue(String html, String classToken, Pattern attrPattern) {
        if (!StringUtils.hasText(html)) {
            return null;
        }
        int idx = html.indexOf(classToken);
        if (idx < 0) {
            return null;
        }
        int openStart = html.lastIndexOf('<', idx);
        int openEnd = html.indexOf('>', idx);
        if (openStart < 0 || openEnd < 0) {
            return null;
        }
        Matcher matcher = attrPattern.matcher(html.substring(openStart, openEnd + 1));
        if (!matcher.find()) {
            return null;
        }
        String value = matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String pageTitle(String html) {
        Matcher matcher = TITLE_PATTERN.matcher(html);
        return matcher.find() ? cleanText(decodeEntities(matcher.group(1))) : null;
    }

    private String stripTags(String html) {
        return TAG_PATTERN.matcher(html).replaceAll(" ");
    }

    private String cleanText(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String cleaned = WHITESPACE_PATTERN.matcher(decodeEntities(text)).replaceAll(" ").trim();
        return StringUtils.hasText(cleaned) ? cleaned : null;
    }

    private String decodeEntities(String text) {
        return text.replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'");
    }

    private String originOf(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (host == null) {
                return url;
            }
            return scheme + "://" + host;
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    /**
     * 作者地址可能是相对路径 / 协议相对地址，尽量解析成绝对地址（失败时原样返回）。
     */
    private String absoluteOrRaw(String baseUrl, String value) {
        try {
            return URI.create(baseUrl).resolve(value).toString();
        } catch (IllegalArgumentException e) {
            return value;
        }
    }

    private String truncate(String value, int max) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    /* ---------------- 落库与转换 ---------------- */

    /**
     * 同文章同来源地址只保留一条：已存在则更新（重新验证 / 重新解析），否则新建。
     */
    private void save(Long articleId, String sourceUrl, String targetUrl, boolean verified, MentionMeta meta) {
        LocalDateTime now = LocalDateTime.now();
        List<BlogWebmention> existing = webmentionMapper.selectList(new LambdaQueryWrapper<BlogWebmention>()
                .eq(BlogWebmention::getArticleId, articleId)
                .eq(BlogWebmention::getSourceUrl, sourceUrl)
                .orderByDesc(BlogWebmention::getId)
                .last("LIMIT 1"));
        if (!existing.isEmpty()) {
            BlogWebmention record = existing.get(0);
            webmentionMapper.update(null, new LambdaUpdateWrapper<BlogWebmention>()
                    .eq(BlogWebmention::getId, record.getId())
                    .set(BlogWebmention::getTargetUrl, targetUrl)
                    .set(BlogWebmention::getStatus, verified ? 1 : 2)
                    .set(BlogWebmention::getMentionType, meta.mentionType())
                    .set(BlogWebmention::getAuthorName, meta.authorName())
                    .set(BlogWebmention::getAuthorUrl, meta.authorUrl())
                    .set(BlogWebmention::getContentExcerpt, meta.contentExcerpt())
                    .set(BlogWebmention::getVerifiedAt, verified ? now : null));
            return;
        }
        BlogWebmention mention = new BlogWebmention();
        mention.setArticleId(articleId);
        mention.setSourceUrl(sourceUrl);
        mention.setTargetUrl(targetUrl);
        mention.setStatus(verified ? 1 : 2);
        mention.setMentionType(meta.mentionType());
        mention.setAuthorName(meta.authorName());
        mention.setAuthorUrl(meta.authorUrl());
        mention.setContentExcerpt(meta.contentExcerpt());
        mention.setVerifiedAt(verified ? now : null);
        webmentionMapper.insert(mention);
    }

    private BlogWebmention getOrThrow(Long id) {
        BlogWebmention mention = webmentionMapper.selectById(id);
        if (mention == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "提及不存在");
        }
        return mention;
    }

    private Map<Long, String> articleTitles(List<BlogWebmention> mentions) {
        List<Long> ids = mentions.stream()
                .map(BlogWebmention::getArticleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> titles = new HashMap<>();
        for (BlogArticle article : articleMapper.selectBatchIds(ids)) {
            titles.put(article.getId(), article.getTitle());
        }
        return titles;
    }

    private WebmentionVO toVO(BlogWebmention mention) {
        WebmentionVO vo = new WebmentionVO();
        vo.setId(mention.getId());
        vo.setSourceUrl(mention.getSourceUrl());
        vo.setAuthorName(mention.getAuthorName());
        vo.setAuthorUrl(mention.getAuthorUrl());
        vo.setContentExcerpt(mention.getContentExcerpt());
        vo.setMentionType(mention.getMentionType());
        vo.setVerifiedAt(mention.getVerifiedAt());
        vo.setCreateTime(mention.getCreateTime());
        return vo;
    }

    private AdminWebmentionVO toAdminVO(BlogWebmention mention, String articleTitle) {
        AdminWebmentionVO vo = new AdminWebmentionVO();
        vo.setId(mention.getId());
        vo.setArticleId(mention.getArticleId());
        vo.setArticleTitle(articleTitle);
        vo.setSourceUrl(mention.getSourceUrl());
        vo.setTargetUrl(mention.getTargetUrl());
        vo.setStatus(mention.getStatus());
        vo.setAuthorName(mention.getAuthorName());
        vo.setAuthorUrl(mention.getAuthorUrl());
        vo.setContentExcerpt(mention.getContentExcerpt());
        vo.setMentionType(mention.getMentionType());
        vo.setVerifiedAt(mention.getVerifiedAt());
        vo.setCreateTime(mention.getCreateTime());
        return vo;
    }

    /**
     * 解析出的来源页面元数据。
     */
    private record MentionMeta(String mentionType, String authorName, String authorUrl, String contentExcerpt) {

        static MentionMeta empty(String sourceUrl) {
            String host = sourceUrl;
            try {
                URI uri = URI.create(sourceUrl);
                host = uri.getHost() != null ? uri.getHost() : sourceUrl;
            } catch (IllegalArgumentException ignored) {
                // 地址异常时保留原始值
            }
            return new MentionMeta(DEFAULT_MENTION_TYPE, host, sourceUrl, null);
        }
    }
}
