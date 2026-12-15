package com.noframe.push.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.common.exception.BusinessException;
import com.noframe.push.dto.PushSubscribeRequest;
import com.noframe.push.entity.WebPushSubscription;
import com.noframe.push.mapper.WebPushSubscriptionMapper;
import com.noframe.push.service.WebPushConfigService.WebPushSettings;
import com.noframe.push.vo.PushPublicConfigVO;
import com.noframe.site.service.SiteUrlProvider;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import nl.martijndwars.webpush.Utils;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Security;
import java.security.spec.ECGenParameterSpec;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PWA Web Push 订阅管理与新文章推送。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebPushService {

    private final WebPushSubscriptionMapper subscriptionMapper;
    private final WebPushConfigService configService;
    private final SiteUrlProvider siteUrlProvider;
    private final ObjectMapper objectMapper;

    @PostConstruct
    void registerProvider() {
        if (Security.getProvider("BC") == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
    }

    public PushPublicConfigVO publicConfig() {
        WebPushSettings settings = configService.settings();
        return new PushPublicConfigVO(settings.configured(), settings.configured() ? settings.publicKey() : "");
    }

    public void subscribe(PushSubscribeRequest request, Long userId, String userAgent) {
        String endpoint = request.getEndpoint().trim();
        if (!endpoint.startsWith("https://")) {
            throw new BusinessException("Push 端点必须为 HTTPS 地址");
        }
        String hash = sha256Hex(endpoint);
        WebPushSubscription existing = subscriptionMapper.selectOne(
                new LambdaQueryWrapper<WebPushSubscription>()
                        .eq(WebPushSubscription::getEndpointHash, hash));
        if (existing == null) {
            WebPushSubscription subscription = new WebPushSubscription();
            subscription.setUserId(userId);
            subscription.setEndpoint(endpoint);
            subscription.setEndpointHash(hash);
            subscription.setP256dh(request.getKeys().getP256dh().trim());
            subscription.setAuth(request.getKeys().getAuth().trim());
            subscription.setUserAgent(userAgent == null ? "" : truncate(userAgent, 500));
            subscription.setStatus(1);
            subscriptionMapper.insert(subscription);
            return;
        }
        existing.setP256dh(request.getKeys().getP256dh().trim());
        existing.setAuth(request.getKeys().getAuth().trim());
        existing.setUserAgent(userAgent == null ? "" : truncate(userAgent, 500));
        existing.setStatus(1);
        if (userId != null) {
            existing.setUserId(userId);
        }
        subscriptionMapper.updateById(existing);
    }

    public void unsubscribe(String endpoint) {
        if (!StringUtils.hasText(endpoint)) {
            return;
        }
        subscriptionMapper.delete(new LambdaQueryWrapper<WebPushSubscription>()
                .eq(WebPushSubscription::getEndpointHash, sha256Hex(endpoint.trim())));
    }

    /**
     * 生成一组新的 VAPID 密钥（Base64URL，无填充）。
     */
    public Map<String, String> generateKeys() {
        registerProvider();
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("ECDH", "BC");
            generator.initialize(new ECGenParameterSpec("prime256v1"));
            KeyPair pair = generator.generateKeyPair();
            byte[] publicBytes = Utils.encode((org.bouncycastle.jce.interfaces.ECPublicKey) pair.getPublic());
            byte[] privateBytes = Utils.encode((org.bouncycastle.jce.interfaces.ECPrivateKey) pair.getPrivate());
            Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
            Map<String, String> result = new LinkedHashMap<>();
            result.put("publicKey", encoder.encodeToString(publicBytes));
            result.put("privateKey", encoder.encodeToString(privateBytes));
            return result;
        } catch (Exception e) {
            throw new BusinessException("生成 VAPID 密钥失败：" + e.getMessage());
        }
    }

    /**
     * 文章发布后向浏览器订阅者推送通知；异步执行，失败只记录日志。
     */
    @Async
    public void sendNewArticle(ArticlePublishedEvent event) {
        if (event == null || event.articleId() == null || !StringUtils.hasText(event.slug())) {
            return;
        }
        WebPushSettings settings = configService.settings();
        if (!settings.configured()) {
            return;
        }
        List<WebPushSubscription> subscriptions = subscriptionMapper.selectList(
                new LambdaQueryWrapper<WebPushSubscription>().eq(WebPushSubscription::getStatus, 1));
        if (subscriptions.isEmpty()) {
            return;
        }
        String payload;
        try {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("title", "NOFRAME 新文章");
            data.put("body", event.title() + (StringUtils.hasText(event.summary()) ? " · " + event.summary() : ""));
            data.put("url", siteUrlProvider.domain() + "/journal/" + event.slug());
            data.put("icon", "/icon-192.png");
            data.put("tag", "article-" + event.articleId());
            payload = objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.warn("Web Push 消息序列化失败: {}", e.getMessage());
            return;
        }
        PushService pushService;
        try {
            pushService = new PushService(settings.publicKey(), settings.privateKey(), settings.subject());
        } catch (Exception e) {
            log.warn("Web Push VAPID 密钥无效，请重新生成: {}", e.getMessage());
            return;
        }
        byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
        for (WebPushSubscription subscription : subscriptions) {
            try {
                Notification notification = new Notification(
                        subscription.getEndpoint(), subscription.getP256dh(), subscription.getAuth(), payloadBytes);
                HttpResponse response = pushService.send(notification);
                int status = response.getStatusLine().getStatusCode();
                if (status >= 200 && status < 300) {
                    subscriptionMapper.update(null, new LambdaUpdateWrapper<WebPushSubscription>()
                            .eq(WebPushSubscription::getId, subscription.getId())
                            .set(WebPushSubscription::getLastSuccessTime, LocalDateTime.now()));
                } else if (status == 404 || status == 410) {
                    subscriptionMapper.update(null, new LambdaUpdateWrapper<WebPushSubscription>()
                            .eq(WebPushSubscription::getId, subscription.getId())
                            .set(WebPushSubscription::getStatus, 0));
                } else {
                    log.warn("Web Push 推送返回异常状态: subscriptionId={}, status={}",
                            subscription.getId(), status);
                }
            } catch (Exception e) {
                log.warn("Web Push 推送失败: subscriptionId={}, error={}",
                        subscription.getId(), e.getMessage());
            }
        }
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
