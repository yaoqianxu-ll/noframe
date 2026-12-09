package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 发送测试邮件请求。
 */
@Data
@Schema(description = "发送测试邮件")
public class MailTestRequest {

    @NotBlank(message = "收件邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;
}
