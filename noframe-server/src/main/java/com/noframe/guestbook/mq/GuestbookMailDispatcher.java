package com.noframe.guestbook.mq;

import com.noframe.auth.service.EmailSender;
import com.noframe.auth.service.MailConfigService;
import com.noframe.auth.service.MailConfigService.MailSettings;
import com.noframe.auth.util.EmailTemplateRenderer;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.config.NoframeProperties;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 将留言板新留言通知发送到管理员绑定的邮箱（Rabbit 消费者与本地降级共用）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuestbookMailDispatcher {

    private final SysUserMapper userMapper;
    private final EmailSender emailSender;
    private final MailConfigService mailConfigService;
    private final SiteUrlProvider siteUrlProvider;
    private final NoframeProperties properties;

    public void dispatch(GuestbookMailEvent event) {
        if (event == null) {
            return;
        }
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled() || !settings.configured()) {
            log.info("邮件服务未启用或未配置，跳过留言板邮件通知: guestbookId={}", event.getGuestbookId());
            return;
        }
        List<SysUser> admins = userMapper.selectActiveAdminsWithEmail();
        if (admins == null || admins.isEmpty()) {
            return;
        }
        String siteUrl = siteUrlProvider.domain();
        String adminUrl = resolveAdminUrl();
        EmailContent content = EmailTemplateRenderer.guestbookNotice(
                event.getNickname(), event.getContent(), siteUrl, adminUrl);
        for (SysUser admin : admins) {
            try {
                emailSender.sendHtml(admin.getEmail(), content);
            } catch (RuntimeException e) {
                log.warn("留言板邮件通知发送失败: guestbookId={}, adminId={}, error={}",
                        event.getGuestbookId(), admin.getId(), e.getMessage());
            }
        }
    }

    private String resolveAdminUrl() {
        String adminUrl = properties.getAdminUrl();
        if (StringUtils.hasText(adminUrl)) {
            return adminUrl.trim().replaceAll("/$", "");
        }
        return "";
    }
}
