package com.noframe.webhook.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.webhook.dto.WebhookSaveRequest;
import com.noframe.webhook.entity.UserWebhook;
import com.noframe.webhook.mapper.UserWebhookMapper;
import com.noframe.webhook.util.WebhookUrlValidator;
import com.noframe.webhook.vo.UserWebhookVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 用户文章推送 Webhook 配置服务。
 */
@Service
@RequiredArgsConstructor
public class UserWebhookService {

    private final UserWebhookMapper webhookMapper;
    private final WebhookSender webhookSender;
    private final SiteUrlProvider siteUrlProvider;

    public UserWebhookVO get(Long userId) {
        UserWebhook webhook = findByUserId(userId);
        return webhook == null ? null : toVO(webhook);
    }

    @Transactional
    public UserWebhookVO save(Long userId, WebhookSaveRequest request) {
        String url = WebhookUrlValidator.validate(request.getType(), request.getUrl());
        String secret = request.getSecret() == null ? "" : request.getSecret().trim();
        UserWebhook existing = findByUserId(userId);
        if (existing == null) {
            UserWebhook webhook = new UserWebhook();
            webhook.setUserId(userId);
            webhook.setType(request.getType().name());
            webhook.setWebhookUrl(url);
            webhook.setSecret(secret);
            webhook.setEnabled(Boolean.FALSE.equals(request.getEnabled()) ? 0 : 1);
            webhookMapper.insert(webhook);
            return toVO(webhook);
        }
        boolean typeChanged = !Objects.equals(existing.getType(), request.getType().name());
        existing.setType(request.getType().name());
        existing.setWebhookUrl(url);
        // 留空表示保留原密钥；切换机器人类型时旧密钥不再适用
        if (StringUtils.hasText(secret)) {
            existing.setSecret(secret);
        } else if (typeChanged) {
            existing.setSecret("");
        }
        if (request.getEnabled() != null) {
            existing.setEnabled(request.getEnabled() ? 1 : 0);
        }
        webhookMapper.updateById(existing);
        return toVO(existing);
    }

    @Transactional
    public void delete(Long userId) {
        webhookMapper.delete(new LambdaQueryWrapper<UserWebhook>()
                .eq(UserWebhook::getUserId, userId));
    }

    /**
     * 发送测试消息，结果同步返回给用户。
     */
    public void test(Long userId) {
        UserWebhook webhook = findByUserId(userId);
        if (webhook == null) {
            throw new BusinessException("请先保存 Webhook 配置");
        }
        if (!Objects.equals(webhook.getEnabled(), 1)) {
            throw new BusinessException("请先启用 Webhook 推送");
        }
        try {
            webhookSender.send(webhook, "NOFRAME Webhook 测试",
                    "配置成功，新文章发布时会推送到这里。", siteUrlProvider.domain());
            markPushResult(webhook.getId(), true);
        } catch (RuntimeException e) {
            markPushResult(webhook.getId(), false);
            throw e;
        }
    }

    public List<UserWebhook> listEnabled() {
        return webhookMapper.selectList(new LambdaQueryWrapper<UserWebhook>()
                .eq(UserWebhook::getEnabled, 1));
    }

    public void markPushResult(Long id, boolean success) {
        try {
            webhookMapper.update(null, new LambdaUpdateWrapper<UserWebhook>()
                    .eq(UserWebhook::getId, id)
                    .set(UserWebhook::getLastPushTime, LocalDateTime.now())
                    .set(UserWebhook::getLastPushStatus, success ? 1 : 0));
        } catch (RuntimeException ignored) {
            // 推送结果仅用于页面展示，记录失败不影响文章发布
        }
    }

    private UserWebhook findByUserId(Long userId) {
        return webhookMapper.selectOne(new LambdaQueryWrapper<UserWebhook>()
                .eq(UserWebhook::getUserId, userId));
    }

    private UserWebhookVO toVO(UserWebhook webhook) {
        UserWebhookVO vo = new UserWebhookVO();
        vo.setId(webhook.getId());
        vo.setType(webhook.getType());
        vo.setUrl(webhook.getWebhookUrl());
        vo.setSecretSet(StringUtils.hasText(webhook.getSecret()));
        vo.setEnabled(Objects.equals(webhook.getEnabled(), 1));
        vo.setLastPushTime(webhook.getLastPushTime());
        vo.setLastPushStatus(webhook.getLastPushStatus());
        return vo;
    }
}
