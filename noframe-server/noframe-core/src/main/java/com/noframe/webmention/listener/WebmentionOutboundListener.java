package com.noframe.webmention.listener;

import com.noframe.article.entity.BlogArticle;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.site.service.SiteUrlProvider;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 出站 Webmention：文章发布后扫描正文里的外站链接，发现对方的 Webmention 端点并发送提及。
 *
 * <p>全程异步执行（独立小线程池），任何异常都只记录日志，不影响文章发布主链路。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebmentionOutboundListener {

    private static final int MAX_LINKS = 15;
    private static final int MAX_DISCOVERY_BYTES = 200 * 1024;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(5);
    private static final String USER_AGENT = "NOFRAME-Webmention/1.0";
    private static final String LINK_ARTICLE_PREFIX = "/journal/";

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s\"'<>()\\[\\]{}`]+");
    private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[.,;:!?，。；：、！？]+$");
    private static final Pattern LINK_TAG_PATTERN = Pattern.compile("(?is)<link\\b[^>]*>");
    private static final Pattern REL_PATTERN =
            Pattern.compile("(?i)\\brel\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern HREF_PATTERN =
            Pattern.compile("(?i)\\bhref\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern HEADER_REL_PATTERN = Pattern.compile("(?i)rel\\s*=\\s*\"?[^\",]{0,40}webmention");
    private static final Pattern ANGLE_URL_PATTERN = Pattern.compile("<([^>]*)>");

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final BlogArticleMapper articleMapper;
    private final SiteUrlProvider siteUrlProvider;

    private final ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "webmention-outbound");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    /**
     * 文章发布（事务提交后）触发：仅提交异步任务，立即返回，不阻塞发布线程。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onArticlePublished(ArticlePublishedEvent event) {
        try {
            if (event == null || event.articleId() == null || !StringUtils.hasText(event.slug())) {
                return;
            }
            executor.submit(() -> dispatch(event.articleId(), event.slug()));
        } catch (Exception e) {
            log.warn("Webmention 出站任务提交失败: {}", e.getMessage());
        }
    }

    /**
     * 异步任务主体：重新读取文章正文，提取外站链接并逐个发送 Webmention。
     */
    private void dispatch(Long articleId, String eventSlug) {
        try {
            BlogArticle article = articleMapper.selectById(articleId);
            if (article == null || !StringUtils.hasText(article.getContent())) {
                return;
            }
            String slug = StringUtils.hasText(article.getSlug()) ? article.getSlug() : eventSlug;
            String domain = siteUrlProvider.domain();
            if (!StringUtils.hasText(slug) || !StringUtils.hasText(domain)) {
                return;
            }
            String articleUrl = domain + LINK_ARTICLE_PREFIX + slug;
            for (String target : externalLinks(article.getContent(), hostOf(domain))) {
                try {
                    sendWebmention(articleUrl, target);
                } catch (Exception e) {
                    log.debug("Webmention 发送异常: target={}, 原因={}", target, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("Webmention 出站发现失败: articleId={}, 原因={}", articleId, e.getMessage());
        }
    }

    /**
     * 从正文里提取 http(s) 外站链接：去重、排除本站域名、最多 15 个。
     */
    private List<String> externalLinks(String content, String siteHost) {
        Set<String> links = new LinkedHashSet<>();
        Matcher matcher = URL_PATTERN.matcher(content);
        while (matcher.find() && links.size() < MAX_LINKS) {
            String url = TRAILING_PUNCTUATION.matcher(matcher.group()).replaceAll("");
            if (!StringUtils.hasText(url)) {
                continue;
            }
            String host = hostOf(url);
            if (!StringUtils.hasText(host)) {
                continue;
            }
            if (StringUtils.hasText(siteHost) && siteHost.equalsIgnoreCase(host)) {
                continue;
            }
            links.add(url);
        }
        return new ArrayList<>(links);
    }

    /**
     * 对一个外站链接执行：发现端点 → POST source / target。
     */
    private void sendWebmention(String articleUrl, String targetUrl) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(targetUrl))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .GET()
                .build();
        HttpResponse<InputStream> response = HTTP_CLIENT.send(
                request, HttpResponse.BodyHandlers.ofInputStream());
        String endpoint = null;
        try (InputStream body = response.body()) {
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.debug("Webmention 外链返回非 2xx，跳过: target={}, status={}", targetUrl, response.statusCode());
                return;
            }
            String html = new String(body.readNBytes(MAX_DISCOVERY_BYTES), StandardCharsets.UTF_8);
            endpoint = discoverFromHtml(html, targetUrl);
        }
        if (endpoint == null) {
            endpoint = discoverFromHeaders(response.headers().allValues("link"), targetUrl);
        }
        if (endpoint == null) {
            log.debug("未发现 Webmention 端点: target={}", targetUrl);
            return;
        }

        String form = "source=" + URLEncoder.encode(articleUrl, StandardCharsets.UTF_8)
                + "&target=" + URLEncoder.encode(targetUrl, StandardCharsets.UTF_8);
        HttpRequest post = HttpRequest.newBuilder(URI.create(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", USER_AGENT)
                .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                .build();
        HttpResponse<Void> result = HTTP_CLIENT.send(post, HttpResponse.BodyHandlers.discarding());
        int status = result.statusCode();
        if (status >= 200 && status < 300) {
            log.info("Webmention 已发送: target={}, endpoint={}, status={}", targetUrl, endpoint, status);
        } else {
            log.warn("Webmention 发送被拒绝: target={}, endpoint={}, status={}", targetUrl, endpoint, status);
        }
    }

    /**
     * 从 HTML 的 &lt;link rel="webmention" href="..."&gt; 发现端点（兼容 rel="http://webmention.org/"）。
     */
    private String discoverFromHtml(String html, String baseUrl) {
        Matcher tagMatcher = LINK_TAG_PATTERN.matcher(html);
        while (tagMatcher.find()) {
            String tag = tagMatcher.group();
            String rel = attrValue(REL_PATTERN, tag);
            if (!isWebmentionRel(rel)) {
                continue;
            }
            String href = attrValue(HREF_PATTERN, tag);
            if (!StringUtils.hasText(href)) {
                continue;
            }
            return resolve(baseUrl, href.trim());
        }
        return null;
    }

    /**
     * 从响应头 Link 发现端点：Link: &lt;https://example.com/webmention&gt;; rel="webmention"。
     */
    private String discoverFromHeaders(List<String> linkHeaders, String baseUrl) {
        if (linkHeaders == null || linkHeaders.isEmpty()) {
            return null;
        }
        for (String header : linkHeaders) {
            if (!StringUtils.hasText(header)) {
                continue;
            }
            for (String part : header.split(",(?=\\s*<)")) {
                if (!HEADER_REL_PATTERN.matcher(part).find()) {
                    continue;
                }
                Matcher urlMatcher = ANGLE_URL_PATTERN.matcher(part);
                if (urlMatcher.find() && StringUtils.hasText(urlMatcher.group(1))) {
                    return resolve(baseUrl, urlMatcher.group(1).trim());
                }
            }
        }
        return null;
    }

    private boolean isWebmentionRel(String rel) {
        if (!StringUtils.hasText(rel)) {
            return false;
        }
        String lower = rel.toLowerCase(Locale.ROOT);
        return lower.contains("webmention");
    }

    private String attrValue(Pattern pattern, String tag) {
        Matcher matcher = pattern.matcher(tag);
        if (!matcher.find()) {
            return null;
        }
        for (int i = 1; i <= matcher.groupCount(); i++) {
            if (matcher.group(i) != null) {
                return matcher.group(i);
            }
        }
        return null;
    }

    /**
     * 相对端地址按目标 URL 解析成绝对地址。
     */
    private String resolve(String baseUrl, String href) {
        try {
            return URI.create(baseUrl).resolve(href).toString();
        } catch (IllegalArgumentException e) {
            return href;
        }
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
}
