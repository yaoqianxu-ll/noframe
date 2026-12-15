package com.noframe.auth.service;

import com.noframe.auth.service.MailConfigService.MailSettings;
import com.noframe.auth.util.EmailTemplateRenderer;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.Properties;

/**
 * 邮件发送器：支持管理后台动态配置 SMTP，未启用时不实际发送且不输出验证码。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSender {

    private final MailConfigService mailConfigService;
    private final NoframeProperties properties;

    public void sendCode(String email, String code, String scene) {
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled()) {
            log.info("邮件服务未启用，验证码邮件未实际发送, email={}", email);
            return;
        }
        if (!settings.configured()) {
            throw new BusinessException("邮件服务未配置，请在管理后台填写 SMTP 配置");
        }
        EmailContent content = EmailTemplateRenderer.verificationCode(scene, code,
                properties.getMail().getCodeExpireMinutes(), properties.getSiteUrl());
        send(settings, email, content);
    }

    public void sendTest(String email) {
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled() || !settings.configured()) {
            throw new BusinessException("请先在管理后台启用并填写完整的邮件配置");
        }
        send(settings, email, EmailTemplateRenderer.test(properties.getSiteUrl()));
    }

    /**
     * 发送 Newsletter 等 HTML 邮件；邮件服务未启用或未配置时抛出业务异常。
     */
    public void sendHtml(String email, EmailContent content) {
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled()) {
            throw new BusinessException("邮件服务未启用，请在管理后台启用邮件配置");
        }
        if (!settings.configured()) {
            throw new BusinessException("邮件服务未配置，请在管理后台填写 SMTP 配置");
        }
        send(settings, email, content);
    }

    private void send(MailSettings settings, String to, EmailContent content) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(settings.host());
        sender.setPort(settings.port());
        sender.setDefaultEncoding("UTF-8");
        if (StringUtils.hasText(settings.username())) {
            sender.setUsername(settings.username());
            sender.setPassword(settings.password());
        }

        Properties mailProperties = sender.getJavaMailProperties();
        mailProperties.put("mail.smtp.auth", String.valueOf(StringUtils.hasText(settings.username())));
        if (settings.ssl()) {
            mailProperties.put("mail.smtp.ssl.enable", "true");
        } else {
            mailProperties.put("mail.smtp.starttls.enable", "true");
        }
        mailProperties.put("mail.smtp.connectiontimeout", "8000");
        mailProperties.put("mail.smtp.timeout", "8000");
        mailProperties.put("mail.smtp.writetimeout", "8000");

        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(settings.from());
            helper.setTo(to);
            helper.setSubject(content.subject());
            helper.setText(content.text(), content.html());
            helper.setSentDate(new Date());
            sender.send(message);
        } catch (MessagingException e) {
            log.warn("邮件内容生成失败: {}", e.getMessage());
            throw new BusinessException("邮件内容生成失败，请检查发件人地址格式");
        } catch (MailAuthenticationException e) {
            log.warn("SMTP 认证失败: {}", e.getMessage());
            throw new BusinessException("SMTP 认证失败，请重新生成并填写邮箱授权码");
        } catch (MailException e) {
            log.warn("邮件发送失败: {}", e.getMessage());
            throw new BusinessException("邮件发送失败，请检查 SMTP 配置");
        }
    }
}
