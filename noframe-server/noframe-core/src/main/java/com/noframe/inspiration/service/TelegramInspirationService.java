package com.noframe.inspiration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.inspiration.entity.BlogInspiration;
import com.noframe.inspiration.mapper.BlogInspirationMapper;
import com.noframe.site.entity.SysSiteConfig;
import com.noframe.site.mapper.SysSiteConfigMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Telegram 灵感机器人：解析 Bot Update 落库为灵感，并提供图片代理与确认回复。
 *
 * <p>配置来自 {@code sys_site_config} 的 {@code telegram} 分组，Bot Token 只保存在服务端，不写入日志。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramInspirationService {

    private static final String TELEGRAM_GROUP = "telegram";
    private static final String API_BASE = "https://api.telegram.org";
    private static final String FILE_BASE = "https://api.telegram.org/file";
    private static final String SOURCE_TELEGRAM = "TELEGRAM";
    private static final int STATUS_INBOX = 0;
    private static final int CONTENT_LIMIT = 2000;
    private static final Pattern FILE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,256}$");
    private static final Pattern URL_PATTERN = Pattern.compile("^https?://\\S+$");
    private static final Pattern URL_IN_TEXT_PATTERN = Pattern.compile("https?://\\S+");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final BlogInspirationMapper inspirationMapper;
    private final SysSiteConfigMapper configMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final ObjectMapper objectMapper;

    /** Telegram 相关站点配置快照。 */
    public record TelegramConfig(boolean enabled, String botToken, String webhookSecret, String ownerUserId) {
    }

    /** 代理下载后打开的图片流与内容类型（调用方负责关闭输入流）。 */
    public record ImageStream(InputStream stream, String contentType) {
    }

    /** 读取最新 Telegram 配置（每次读库，后台保存后即时生效）。 */
    public TelegramConfig config() {
        Map<String, String> values = new LinkedHashMap<>();
        configMapper.selectList(new LambdaQueryWrapper<SysSiteConfig>()
                        .eq(SysSiteConfig::getConfigGroup, TELEGRAM_GROUP))
                .forEach(config -> values.put(config.getConfigKey(),
                        config.getConfigValue() == null ? "" : config.getConfigValue()));
        return new TelegramConfig(
                parseBoolean(values.get("telegram_enabled")),
                trim(values.get("telegram_bot_token")),
                trim(values.get("telegram_webhook_secret")),
                trim(values.get("telegram_owner_user_id")));
    }

    /**
     * 处理一条 Telegram Update：校验 secret、解析文本 / 链接 / 图片并落库，最后尝试回一条确认消息。
     * 未启用时静默返回；secret 不匹配抛出 403 业务异常。
     */
    @Transactional
    public void processUpdate(String secretToken, String body) {
        TelegramConfig config = config();
        if (!config.enabled()) {
            return;
        }
        if (StringUtils.hasText(config.webhookSecret())
                && !config.webhookSecret().equals(secretToken == null ? "" : secretToken.trim())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "Telegram Webhook Secret 校验失败");
        }
        if (!StringUtils.hasText(body)) {
            return;
        }

        JsonNode message;
        try {
            JsonNode root = objectMapper.readTree(body);
            message = root.path("message");
        } catch (IOException e) {
            log.warn("Telegram Update 解析失败: {}", e.getMessage());
            return;
        }
        if (message.isMissingNode() || message.isNull()) {
            return;
        }

        String text = firstText(message, "text", "caption");
        String url = extractUrl(message, text);
        String fileId = largestPhotoFileId(message);

        String type;
        String imageUrl = null;
        String finalUrl = null;
        if (StringUtils.hasText(fileId)) {
            type = "IMAGE";
            imageUrl = "/api/v1/webhook/telegram/image/" + fileId;
            finalUrl = url;
        } else if (StringUtils.hasText(url)) {
            type = "LINK";
            finalUrl = url;
        } else {
            type = "TEXT";
        }
        if (!StringUtils.hasText(text) && !StringUtils.hasText(url) && !StringUtils.hasText(fileId)) {
            return;
        }

        Long userId = resolveOwnerUserId(config.ownerUserId());
        if (userId == null) {
            log.warn("Telegram 灵感缺少归属用户：未配置 telegram_owner_user_id 且无可用管理员");
            return;
        }

        BlogInspiration inspiration = new BlogInspiration();
        inspiration.setUserId(userId);
        inspiration.setType(type);
        inspiration.setContent(clamp(text, CONTENT_LIMIT));
        inspiration.setUrl(finalUrl);
        inspiration.setImageUrl(imageUrl);
        inspiration.setSource(SOURCE_TELEGRAM);
        inspiration.setStatus(STATUS_INBOX);
        inspirationMapper.insert(inspiration);

        sendConfirmation(config.botToken(), message);
    }

    /**
     * 通过 Bot 代理打开图片流：先 getFile 取 file_path，再打开文件下载流。找不到或失败返回 null。
     * 返回的 {@link ImageStream#stream()} 由调用方在使用后关闭。
     */
    public ImageStream openImage(String fileId) {
        if (!StringUtils.hasText(fileId) || !FILE_ID_PATTERN.matcher(fileId).matches()) {
            return null;
        }
        TelegramConfig config = config();
        if (!StringUtils.hasText(config.botToken())) {
            return null;
        }
        String token = config.botToken();
        try {
            String getFileUrl = API_BASE + "/bot" + token + "/getFile?file_id="
                    + URLEncoder.encode(fileId, StandardCharsets.UTF_8);
            HttpResponse<String> getFileResponse = HTTP_CLIENT.send(
                    HttpRequest.newBuilder(URI.create(getFileUrl)).timeout(REQUEST_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (getFileResponse.statusCode() < 200 || getFileResponse.statusCode() >= 300) {
                return null;
            }
            JsonNode root = objectMapper.readTree(getFileResponse.body());
            if (!root.path("ok").asBoolean(false)) {
                return null;
            }
            String filePath = root.path("result").path("file_path").asText("");
            if (!StringUtils.hasText(filePath)) {
                return null;
            }
            String fileUrl = FILE_BASE + "/bot" + token + "/" + filePath;
            HttpResponse<InputStream> response = HTTP_CLIENT.send(
                    HttpRequest.newBuilder(URI.create(fileUrl)).timeout(REQUEST_TIMEOUT).GET().build(),
                    HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300 || response.body() == null) {
                closeQuietly(response.body());
                return null;
            }
            return new ImageStream(response.body(), contentType(filePath));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | RuntimeException e) {
            // 不拼接含 token 的异常详情
            log.warn("Telegram 图片代理下载失败: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private void closeQuietly(InputStream stream) {
        if (stream == null) {
            return;
        }
        try {
            stream.close();
        } catch (IOException ignored) {
            // 关闭失败可忽略
        }
    }

    /** 尽力回一条「已收进灵感箱」确认消息，失败只记日志。 */
    private void sendConfirmation(String botToken, JsonNode message) {
        if (!StringUtils.hasText(botToken)) {
            return;
        }
        long chatId = message.path("chat").path("id").asLong(0);
        if (chatId == 0) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("chat_id", chatId);
            payload.put("text", "已收进灵感箱 📥");
            String body = objectMapper.writeValueAsString(payload);
            String url = API_BASE + "/bot" + botToken + "/sendMessage";
            HttpResponse<String> response = HTTP_CLIENT.send(
                    HttpRequest.newBuilder(URI.create(url))
                            .timeout(REQUEST_TIMEOUT)
                            .header("Content-Type", "application/json; charset=UTF-8")
                            .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Telegram 确认消息发送失败，HTTP {}", response.statusCode());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException e) {
            log.warn("Telegram 确认消息发送失败: {}", e.getClass().getSimpleName());
        }
    }

    /** 归属用户：优先配置的站内用户 ID，为空时取第一个启用中的管理员。 */
    private Long resolveOwnerUserId(String ownerUserId) {
        if (StringUtils.hasText(ownerUserId)) {
            try {
                return Long.parseLong(ownerUserId.trim());
            } catch (NumberFormatException ignored) {
                log.warn("telegram_owner_user_id 不是合法数字：{}", ownerUserId);
            }
        }
        List<Long> adminIds = userRoleMapper.selectActiveAdminUserIds();
        if (adminIds != null && !adminIds.isEmpty()) {
            return adminIds.get(0);
        }
        return null;
    }

    private String firstText(JsonNode message, String... fields) {
        for (String field : fields) {
            JsonNode node = message.path(field);
            if (!node.isMissingNode() && !node.isNull()) {
                String value = node.asText("");
                if (StringUtils.hasText(value)) {
                    return value.trim();
                }
            }
        }
        return "";
    }

    /** 从 entities / caption_entities 中提取第一个 URL；无实体时从文本正则兜底。 */
    private String extractUrl(JsonNode message, String text) {
        String fromEntities = urlFromEntities(message.path("entities"), text);
        if (!StringUtils.hasText(fromEntities)) {
            fromEntities = urlFromEntities(message.path("caption_entities"), text);
        }
        if (StringUtils.hasText(fromEntities)) {
            return fromEntities;
        }
        if (StringUtils.hasText(text)) {
            Matcher matcher = URL_IN_TEXT_PATTERN.matcher(text);
            if (matcher.find()) {
                return matcher.group();
            }
        }
        return null;
    }

    private String urlFromEntities(JsonNode entities, String text) {
        if (entities == null || !entities.isArray()) {
            return null;
        }
        for (JsonNode entity : entities) {
            String entityType = entity.path("type").asText("");
            if ("text_link".equals(entityType)) {
                String url = entity.path("url").asText("");
                if (StringUtils.hasText(url) && URL_PATTERN.matcher(url.trim()).matches()) {
                    return url.trim();
                }
            } else if ("url".equals(entityType) && StringUtils.hasText(text)) {
                int offset = entity.path("offset").asInt(-1);
                int length = entity.path("length").asInt(-1);
                if (offset >= 0 && length > 0 && offset + length <= text.length()) {
                    String url = text.substring(offset, offset + length).trim();
                    if (URL_PATTERN.matcher(url).matches()) {
                        return url;
                    }
                }
            }
        }
        return null;
    }

    /** 取 message.photo 中尺寸最大的一张的 file_id。 */
    private String largestPhotoFileId(JsonNode message) {
        JsonNode photo = message.path("photo");
        if (photo == null || !photo.isArray() || photo.isEmpty()) {
            return null;
        }
        JsonNode largest = null;
        long bestScore = Long.MIN_VALUE;
        for (JsonNode size : photo) {
            long fileSize = size.path("file_size").asLong(0);
            long area = size.path("width").asLong(0) * size.path("height").asLong(0);
            long score = fileSize > 0 ? fileSize : area;
            if (score >= bestScore) {
                bestScore = score;
                largest = size;
            }
        }
        if (largest == null) {
            return null;
        }
        String fileId = largest.path("file_id").asText("");
        return StringUtils.hasText(fileId) ? fileId.trim() : null;
    }

    private String contentType(String filePath) {
        String lower = filePath.toLowerCase();
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }

    private boolean parseBoolean(String value) {
        return "true".equalsIgnoreCase(trim(value)) || "1".equals(trim(value));
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private String clamp(String value, int max) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > max ? trimmed.substring(0, max) : trimmed;
    }
}
