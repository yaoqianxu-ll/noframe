package com.noframe.auth.service;

import com.noframe.auth.service.MailConfigService.MailSettings;
import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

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
        String text = "您正在执行 " + sceneName(scene) + " 操作，验证码：" + code + "，"
                + properties.getMail().getCodeExpireMinutes() + " 分钟内有效。请勿泄露给他人。";
        send(settings, email, "NOFRAME 邮箱验证码", text);
    }

    public void sendTest(String email) {
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled() || !settings.configured()) {
            throw new BusinessException("请先在管理后台启用并填写完整的邮件配置");
        }
        send(settings, email, "NOFRAME 邮件配置测试",
                "这是一封来自 NOFRAME 的测试邮件。若您收到此邮件，说明 SMTP 配置已生效。");
    }

    private void send(MailSettings settings, String to, String subject, String text) {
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

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.from());
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            sender.send(message);
        } catch (MailAuthenticationException e) {
            log.warn("SMTP 认证失败: {}", e.getMessage());
            throw new BusinessException("SMTP 认证失败，请重新生成并填写邮箱授权码");
        } catch (MailException e) {
            log.warn("邮件发送失败: {}", e.getMessage());
            throw new BusinessException("邮件发送失败，请检查 SMTP 配置");
        }
    }

    private String sceneName(String scene) {
        return switch (scene) {
            case "REGISTER" -> "注册";
            case "LOGIN" -> "登录";
            case "RESET" -> "重置密码";
            case "CHANGE" -> "修改邮箱";
            case "USERNAME" -> "修改用户名";
            case "TWO_FACTOR" -> "重置两步验证";
            default -> "身份验证";
        };
    }
}
