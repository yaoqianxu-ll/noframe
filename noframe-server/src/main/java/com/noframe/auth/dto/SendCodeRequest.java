package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 发送邮箱验证码请求。
 */
@Data
@Schema(description = "发送邮箱验证码")
public class SendCodeRequest {

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    private String email;

    @NotBlank(message = "验证码场景不能为空")
    @Pattern(regexp = "REGISTER|LOGIN|RESET|CHANGE|USERNAME|PASSWORD", message = "验证码场景不正确")
    private String scene;
}
