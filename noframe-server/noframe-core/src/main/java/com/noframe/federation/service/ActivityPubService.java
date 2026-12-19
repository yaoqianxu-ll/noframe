package com.noframe.federation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.federation.entity.BlogApFollower;
import com.noframe.federation.mapper.BlogApFollowerMapper;
import com.noframe.federation.service.FederationConfigService.FederationSettings;
import com.noframe.federation.signature.ApSignatureService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/**
 * ActivityPub 核心服务：构造 Actor / Outbox / Followers / Article 对象，处理入站 inbox 活动并投递出站活动。
 *
 * <p>所有返回的 JSON 均以 application/activity+json 下发（webfinger 除外）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityPubService {

    private static final String AS_CONTEXT = "https://www.w3.org/ns/activitystreams";
    private static final String SECURITY_CONTEXT = "https://w3id.org/security/v1";
    private static final String PUBLIC_COLLECTION = "https://www.w3.org/ns/activitystreams#Public";
    private static final String JOURNAL_PREFIX = "/journal/";
    private static final String AP_ARTICLE_PREFIX = "/ap/articles/";
    private static final int PAGE_SIZE = 20;
    private static final int MAX_SUMMARY_LENGTH = 500;
    private static final String USER_AGENT = "NOFRAME-ActivityPub/1.0";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final FederationConfigService configService;
    private final ApSignatureService signatureService;
    private final BlogApFollowerMapper followerMapper;
    private final BlogArticleMapper articleMapper;
    private final ObjectMapper objectMapper;

    /* ==================== WebFinger ==================== */

    /**
     * 生成 WebFinger JRD；用户名或域名不匹配时返回 null（上层回 404）。
     */
    public String webfinger(String resource) {
        if (!StringUtils.hasText(resource) || !resource.trim().regionMatches(true, 0, "acct:", 0, 5)) {
            return null;
        }
        String account = resource.trim().substring(5);
        int at = account.lastIndexOf('@');
        if (at <= 0 || at == account.length() - 1) {
            return null;
        }
        String resourceUser = account.substring(0, at);
        String resourceDomain = account.substring(at + 1);

        FederationSettings settings = configService.settings();
        if (!resourceUser.equalsIgnoreCase(settings.username()) || !domainMatches(resourceDomain)) {
            return null;
        }

        String actorUrl = actorUrl();
        ObjectNode root = objectMapper.createObjectNode();
        root.put("subject", "acct:" + settings.username() + "@" + resourceDomain);
        root.putArray("aliases").add(actorUrl);
        ObjectNode link = root.putArray("links").addObject();
        link.put("rel", "self");
        link.put("type", "application/activity+json");
        link.put("href", actorUrl);
        return toJson(root);
    }

    /* ==================== Actor ==================== */

    public String actorJson() {
        return toJson(person(configService.settings()));
    }

    /* ==================== Outbox ==================== */

    public String outboxCollectionJson() {
        String domain = configService.domain();
        long total = countPublished();
        ObjectNode node = objectMapper.createObjectNode();
        node.put("@context", AS_CONTEXT);
        node.put("id", domain + "/ap/outbox");
        node.put("type", "OrderedCollection");
        node.put("totalItems", total);
        node.put("first", domain + "/ap/outbox?page=1");
        return toJson(node);
    }

    public String outboxPageJson(int page) {
        int current = Math.max(1, page);
        String domain = configService.domain();
        String actorUrl = actorUrl();
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .isNotNull(BlogArticle::getSlug)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId)
                .last("LIMIT " + PAGE_SIZE + " OFFSET " + ((long) (current - 1) * PAGE_SIZE)));

        ObjectNode node = objectMapper.createObjectNode();
        node.put("@context", AS_CONTEXT);
        node.put("id", domain + "/ap/outbox?page=" + current);
        node.put("type", "OrderedCollectionPage");
        node.put("partOf", domain + "/ap/outbox");
        node.put("totalItems", countPublished());
        ArrayNode items = node.putArray("orderedItems");
        for (BlogArticle article : articles) {
            items.add(createActivity(article, domain, actorUrl));
        }
        return toJson(node);
    }

    /* ==================== Followers ==================== */

    public String followersCollectionJson() {
        String domain = configService.domain();
        List<BlogApFollower> followers = followerMapper.selectList(new LambdaQueryWrapper<BlogApFollower>()
                .eq(BlogApFollower::getStatus, 1)
                .orderByDesc(BlogApFollower::getId));
        ObjectNode node = objectMapper.createObjectNode();
        node.put("@context", AS_CONTEXT);
        node.put("id", domain + "/ap/followers");
        node.put("type", "OrderedCollection");
        node.put("totalItems", followers.size());
        ArrayNode items = node.putArray("orderedItems");
        for (BlogApFollower follower : followers) {
            items.add(follower.getActorId());
        }
        return toJson(node);
    }

    /* ==================== Article ==================== */

    /**
     * 返回单篇文章的 Article 对象；不存在或未发布返回 null（上层回 404）。
     */
    public String articleJson(String slug) {
        if (!StringUtils.hasText(slug)) {
            return null;
        }
        BlogArticle article = findPublishedBySlug(slug);
        if (article == null) {
            return null;
        }
        String domain = configService.domain();
        ObjectNode node = articleObject(article, domain, actorUrl());
        node.put("@context", AS_CONTEXT);
        return toJson(node);
    }

    /* ==================== Inbox ==================== */

    /**
     * 处理入站活动：验签通过后按类型处理 Follow / Undo / Delete，其他类型忽略。
     * 验签失败抛 {@link com.noframe.federation.signature.HttpSignatureException}（上层回 401）。
     */
    public void handleInbox(byte[] rawBody, HttpServletRequest request) {
        if (rawBody == null || rawBody.length == 0) {
            throw new IllegalArgumentException("请求体为空");
        }
        JsonNode actorJson = signatureService.verify(request, rawBody);

        JsonNode activity;
        try {
            activity = objectMapper.readTree(rawBody);
        } catch (Exception e) {
            throw new IllegalArgumentException("无法解析 Activity JSON", e);
        }
        String body = new String(rawBody, StandardCharsets.UTF_8);
        String type = text(activity, "type");
        if ("Follow".equalsIgnoreCase(type)) {
            handleFollow(activity, actorJson, body);
        } else if ("Undo".equalsIgnoreCase(type)) {
            handleUndo(activity);
        } else if ("Delete".equalsIgnoreCase(type)) {
            handleDelete(activity);
        } else {
            log.debug("忽略不支持的 ActivityPub 活动类型: {}", type);
        }
    }

    private void handleFollow(JsonNode activity, JsonNode actorJson, String rawBody) {
        String actorId = text(activity, "actor");
        if (!StringUtils.hasText(actorId)) {
            log.warn("Follow 活动缺少 actor，忽略");
            return;
        }
        String inbox = text(actorJson, "inbox");
        String sharedInbox = text(actorJson.path("endpoints"), "sharedInbox");
        String username = parseUsername(actorId);
        String domain = hostOfUrl(actorId);
        upsertFollower(actorId, inbox, sharedInbox, username, domain, rawBody);
        sendAccept(actorId, inbox, activity);
    }

    private void upsertFollower(String actorId, String inbox, String sharedInbox,
                                String username, String domain, String rawBody) {
        BlogApFollower existing = followerMapper.selectOne(new LambdaQueryWrapper<BlogApFollower>()
                .eq(BlogApFollower::getActorId, actorId)
                .last("LIMIT 1"));
        if (existing != null) {
            followerMapper.update(null, new LambdaUpdateWrapper<BlogApFollower>()
                    .eq(BlogApFollower::getId, existing.getId())
                    .set(BlogApFollower::getInboxUrl, inbox)
                    .set(BlogApFollower::getSharedInboxUrl, sharedInbox)
                    .set(BlogApFollower::getUsername, username)
                    .set(BlogApFollower::getDomain, domain)
                    .set(BlogApFollower::getStatus, 1)
                    .set(BlogApFollower::getFollowActivityJson, rawBody));
            return;
        }
        BlogApFollower follower = new BlogApFollower();
        follower.setActorId(actorId);
        follower.setInboxUrl(inbox);
        follower.setSharedInboxUrl(sharedInbox);
        follower.setUsername(username);
        follower.setDomain(domain);
        follower.setStatus(1);
        follower.setFollowActivityJson(rawBody);
        followerMapper.insert(follower);
        log.info("新增 ActivityPub 关注者: actor={}, inbox={}", actorId, inbox);
    }

    private void handleUndo(JsonNode activity) {
        JsonNode object = activity.path("object");
        // 只处理撤销 Follow；其他撤销动作（Like / Announce 等）忽略
        if (!object.isObject() || !"Follow".equalsIgnoreCase(text(object, "type"))) {
            return;
        }
        String actorId = text(activity, "actor");
        if (!StringUtils.hasText(actorId)) {
            actorId = text(object, "actor");
        }
        if (StringUtils.hasText(actorId)) {
            deleteFollowerByActor(actorId);
        }
    }

    private void handleDelete(JsonNode activity) {
        String actorId = text(activity, "actor");
        if (!StringUtils.hasText(actorId) && activity.path("object").isTextual()) {
            actorId = activity.path("object").asText();
        }
        if (StringUtils.hasText(actorId)) {
            deleteFollowerByActor(actorId);
        }
    }

    private void deleteFollowerByActor(String actorId) {
        followerMapper.delete(new LambdaQueryWrapper<BlogApFollower>()
                .eq(BlogApFollower::getActorId, actorId));
    }

    /* ==================== 出站投递 ==================== */

    /**
     * 发布联动：向所有 status=1 的关注者 inbox（优先 sharedInbox）投递 Create 活动。
     * 任何单个投递失败仅记日志，不影响其他关注者。
     */
    public void deliverCreateToFollowers(BlogArticle article) {
        if (article == null || !StringUtils.hasText(article.getSlug())) {
            return;
        }
        List<BlogApFollower> followers = followerMapper.selectList(new LambdaQueryWrapper<BlogApFollower>()
                .eq(BlogApFollower::getStatus, 1));
        if (followers.isEmpty()) {
            return;
        }
        FederationSettings settings = configService.settings();
        PrivateKey privateKey;
        try {
            privateKey = ApSignatureService.parsePrivateKey(settings.privateKeyPem());
        } catch (Exception e) {
            log.warn("ActivityPub 出站投递失败：私钥不可用，原因={}", e.getMessage());
            return;
        }
        String actorUrl = actorUrl();
        String keyId = actorUrl + "#main-key";
        String json = toJson(createActivity(article, configService.domain(), actorUrl));

        for (BlogApFollower follower : followers) {
            String inbox = StringUtils.hasText(follower.getSharedInboxUrl())
                    ? follower.getSharedInboxUrl() : follower.getInboxUrl();
            if (!StringUtils.hasText(inbox)) {
                continue;
            }
            try {
                postActivity(inbox, json, privateKey, keyId);
            } catch (Exception e) {
                log.warn("ActivityPub Create 投递失败: inbox={}, 原因={}", inbox, e.getMessage());
            }
        }
    }

    private void sendAccept(String actorId, String inbox, JsonNode followActivity) {
        if (!StringUtils.hasText(inbox)) {
            log.warn("关注者 {} 缺少 inbox，跳过 Accept", actorId);
            return;
        }
        try {
            FederationSettings settings = configService.settings();
            PrivateKey privateKey = ApSignatureService.parsePrivateKey(settings.privateKeyPem());
            String actorUrl = actorUrl();
            ObjectNode accept = objectMapper.createObjectNode();
            accept.put("@context", AS_CONTEXT);
            accept.put("id", actorUrl + "#accept/" + UUID.randomUUID());
            accept.put("type", "Accept");
            accept.put("actor", actorUrl);
            accept.set("object", followActivity);
            postActivity(inbox, toJson(accept), privateKey, actorUrl + "#main-key");
        } catch (Exception e) {
            log.warn("发送 ActivityPub Accept 失败: inbox={}, 原因={}", inbox, e.getMessage());
        }
    }

    private void postActivity(String inboxUrl, String json, PrivateKey privateKey, String keyId) throws Exception {
        URI uri;
        try {
            uri = URI.create(inboxUrl);
        } catch (IllegalArgumentException e) {
            log.warn("关注者 inbox 地址非法: {}", inboxUrl);
            return;
        }
        String scheme = uri.getScheme();
        if (uri.getHost() == null
                || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))) {
            log.warn("关注者 inbox 必须是 http(s): {}", inboxUrl);
            return;
        }
        var headers = signatureService.sign("post", uri, json, privateKey, keyId);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/activity+json")
                .header("User-Agent", USER_AGENT)
                .header("Date", headers.get("Date"))
                .header("Digest", headers.get("Digest"))
                .header("Signature", headers.get("Signature"))
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            log.info("ActivityPub 活动已投递: inbox={}, status={}", inboxUrl, status);
        } else {
            log.warn("ActivityPub 活动投递被拒绝: inbox={}, status={}", inboxUrl, status);
        }
    }

    /* ==================== JSON 构造 ==================== */

    private ObjectNode person(FederationSettings settings) {
        String domain = configService.domain();
        String actorUrl = domain + "/ap/actor";
        ObjectNode node = objectMapper.createObjectNode();
        node.putArray("@context").add(AS_CONTEXT).add(SECURITY_CONTEXT);
        node.put("id", actorUrl);
        node.put("type", "Person");
        node.put("preferredUsername", settings.username());
        node.put("name", settings.displayName());
        node.put("summary", settings.summary() == null ? "" : settings.summary());
        node.put("url", domain);
        node.put("inbox", domain + "/ap/inbox");
        node.put("outbox", domain + "/ap/outbox");
        node.put("followers", domain + "/ap/followers");

        ObjectNode publicKey = node.putObject("publicKey");
        publicKey.put("id", actorUrl + "#main-key");
        publicKey.put("owner", actorUrl);
        publicKey.put("publicKeyPem", settings.publicKeyPem());

        ObjectNode icon = node.putObject("icon");
        icon.put("type", "Image");
        icon.put("url", configService.iconUrl());

        ObjectNode endpoints = node.putObject("endpoints");
        endpoints.put("sharedInbox", domain + "/ap/inbox");
        return node;
    }

    private ObjectNode articleObject(BlogArticle article, String domain, String actorUrl) {
        String slug = article.getSlug();
        String objectId = domain + AP_ARTICLE_PREFIX + slug;
        String url = domain + JOURNAL_PREFIX + slug;
        String summary = summaryOf(article);
        ObjectNode node = objectMapper.createObjectNode();
        node.put("id", objectId);
        node.put("type", "Article");
        node.put("name", titleOf(article));
        node.put("summary", summary);
        node.put("url", url);
        node.put("attributedTo", actorUrl);
        node.put("published", isoDate(publishTimeOf(article)));
        node.put("content", contentHtml(summary, url));
        node.putArray("to").add(PUBLIC_COLLECTION);
        return node;
    }

    private ObjectNode createActivity(BlogArticle article, String domain, String actorUrl) {
        String slug = article.getSlug();
        ObjectNode create = objectMapper.createObjectNode();
        create.put("@context", AS_CONTEXT);
        create.put("id", domain + AP_ARTICLE_PREFIX + slug + "#create");
        create.put("type", "Create");
        create.put("actor", actorUrl);
        create.put("published", isoDate(publishTimeOf(article)));
        create.putArray("to").add(PUBLIC_COLLECTION);
        create.putArray("cc").add(domain + "/ap/followers");
        create.set("object", articleObject(article, domain, actorUrl));
        return create;
    }

    /* ==================== 查询辅助 ==================== */

    private long countPublished() {
        Long count = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .isNotNull(BlogArticle::getSlug));
        return count == null ? 0 : count;
    }

    private BlogArticle findPublishedBySlug(String slug) {
        List<BlogArticle> found = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug)
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .orderByDesc(BlogArticle::getId)
                .last("LIMIT 1"));
        return found.isEmpty() ? null : found.get(0);
    }

    /* ==================== 通用辅助 ==================== */

    private String actorUrl() {
        return configService.domain() + "/ap/actor";
    }

    private boolean domainMatches(String resourceDomain) {
        String domain = configService.domain();
        String host = hostOfUrl(domain);
        String authority = authorityOf(domain);
        return resourceDomain.equalsIgnoreCase(host)
                || resourceDomain.equalsIgnoreCase(authority)
                || resourceDomain.equalsIgnoreCase(domain);
    }

    private String titleOf(BlogArticle article) {
        return StringUtils.hasText(article.getTitle()) ? article.getTitle() : "无标题";
    }

    private String summaryOf(BlogArticle article) {
        String summary = article.getSummary();
        if (!StringUtils.hasText(summary)) {
            summary = article.getSubtitle();
        }
        if (!StringUtils.hasText(summary)) {
            summary = titleOf(article);
        }
        String value = summary.replaceAll("\\s+", " ").trim();
        return value.length() <= MAX_SUMMARY_LENGTH ? value : value.substring(0, MAX_SUMMARY_LENGTH) + "…";
    }

    private String contentHtml(String summary, String url) {
        return "<p>" + escapeHtml(summary) + "</p><p><a href=\"" + escapeHtml(url)
                + "\" rel=\"nofollow noopener\">阅读全文</a></p>";
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private LocalDateTime publishTimeOf(BlogArticle article) {
        if (article.getPublishTime() != null) {
            return article.getPublishTime();
        }
        if (article.getUpdateTime() != null) {
            return article.getUpdateTime();
        }
        if (article.getCreateTime() != null) {
            return article.getCreateTime();
        }
        return LocalDateTime.now();
    }

    private String isoDate(LocalDateTime time) {
        return time.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
    }

    private String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String hostOfUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        try {
            URI uri = URI.create(url.trim());
            if (uri.getHost() != null) {
                return uri.getHost();
            }
        } catch (IllegalArgumentException ignored) {
            // 无 scheme 时退回手工解析
        }
        String stripped = url.trim().replaceFirst("^[a-zA-Z][a-zA-Z0-9+.-]*://", "");
        int slash = stripped.indexOf('/');
        if (slash >= 0) {
            stripped = stripped.substring(0, slash);
        }
        int colon = stripped.indexOf(':');
        if (colon >= 0) {
            stripped = stripped.substring(0, colon);
        }
        return stripped;
    }

    private String authorityOf(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String stripped = url.trim().replaceFirst("^[a-zA-Z][a-zA-Z0-9+.-]*://", "");
        int slash = stripped.indexOf('/');
        return slash >= 0 ? stripped.substring(0, slash) : stripped;
    }

    private String parseUsername(String actorId) {
        try {
            URI uri = URI.create(actorId);
            String path = uri.getPath();
            if (!StringUtils.hasText(path)) {
                return null;
            }
            String[] segments = path.split("/");
            for (int i = segments.length - 1; i >= 0; i--) {
                if (StringUtils.hasText(segments[i])) {
                    String segment = segments[i];
                    return segment.startsWith("@") ? segment.substring(1) : segment;
                }
            }
        } catch (IllegalArgumentException ignored) {
            // 无法解析时返回 null
        }
        return null;
    }

    private String toJson(ObjectNode node) {
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            throw new IllegalStateException("序列化 ActivityPub JSON 失败", e);
        }
    }
}
