package com.noframe.newsletter.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Newsletter 订阅请求。
 */
@Data
@Schema(description = "订阅 Newsletter 周报")
public class NewsletterSubscribeRequest {

    @Email(message = "邮箱格式不正确")
    @Size(max = 128, message = "邮箱不能超过128个字符")
    private String email;
}
