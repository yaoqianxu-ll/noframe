package com.noframe.newsletter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Newsletter 退订请求（邮件链接带 token，已登录用户可直接按邮箱退订）。
 */
@Data
@Schema(description = "退订 Newsletter 周报")
public class NewsletterUnsubscribeRequest {

    @Size(max = 64, message = "退订令牌过长")
    private String token;

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱不能超过128个字符")
    private String email;
}
