package com.noframe.auth.service;

import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * 邮件发送器。未启用邮件服务时仅记录发送动作，不输出验证码内容。
 */
@Slf4j
@Component
public class EmailSender {

    private final NoframeProperties properties;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public EmailSender(NoframeProperties properties, ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.properties = properties;
        this.mailSenderProvider = mailSenderProvider;
    }

    public void sendCode(String email, String code, String scene) {
        if (!properties.getMail().isEnabled()) {
            log.info("邮件服务未启用，验证码邮件未实际发送, email={}", email);
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            throw new BusinessException("邮件服务未配置，请联系管理员");
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getMail().getFrom());
        message.setTo(email);
        message.setSubject("NOFRAME 邮箱验证码");
        message.setText("您正在执行 " + sceneName(scene) + " 操作，验证码：" + code + "，"
                + properties.getMail().getCodeExpireMinutes() + " 分钟内有效。请勿泄露给他人。");
        sender.send(message);
    }

    private String sceneName(String scene) {
        return switch (scene) {
            case "REGISTER" -> "注册";
            case "LOGIN" -> "登录";
            case "RESET" -> "重置密码";
            case "CHANGE" -> "修改邮箱";
            default -> "身份验证";
        };
    }
}
