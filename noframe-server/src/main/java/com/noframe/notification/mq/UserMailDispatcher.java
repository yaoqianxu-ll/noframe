package com.noframe.notification.mq;

import com.noframe.auth.service.EmailSender;
import com.noframe.auth.service.MailConfigService;
import com.noframe.auth.service.MailConfigService.MailSettings;
import com.noframe.auth.util.EmailTemplateRenderer;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.site.service.SiteUrlProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 发送用户侧邮件通知（评论 / 留言审核结果、站长回复）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserMailDispatcher {

    private final EmailSender emailSender;
    private final MailConfigService mailConfigService;
    private final SiteUrlProvider siteUrlProvider;

    public void dispatch(UserMailEvent event) {
        if (event == null || !StringUtils.hasText(event.getTo())) {
            return;
        }
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled() || !settings.configured()) {
            log.info("邮件服务未启用或未配置，跳过用户邮件通知: type={}", event.getType());
            return;
        }
        String siteUrl = siteUrlProvider.domain();
        EmailContent content = switch (event.getType() == null ? "" : event.getType()) {
            case "REVIEW_RESULT" -> EmailTemplateRenderer.reviewResultNotice(
                    event.getKind(), event.getNickname(), event.getTargetTitle(), event.getExcerpt(),
                    Boolean.TRUE.equals(event.getPassed()), event.getRemark(), siteUrl, event.getLink());
            case "GUESTBOOK_REPLY" -> EmailTemplateRenderer.guestbookReplyNotice(
                    event.getNickname(), event.getExcerpt(), event.getReplyContent(), siteUrl, event.getLink());
            default -> null;
        };
        if (content == null) {
            log.warn("未知的用户邮件通知类型: {}", event.getType());
            return;
        }
        try {
            emailSender.sendHtml(event.getTo(), content);
        } catch (RuntimeException e) {
            log.warn("用户邮件通知发送失败: type={}, error={}", event.getType(), e.getMessage());
        }
    }
}
