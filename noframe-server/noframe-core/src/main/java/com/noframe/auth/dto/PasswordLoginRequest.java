package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 邮箱或用户名密码登录请求。
 */
@Data
@Schema(description = "邮箱或用户名密码登录")
public class PasswordLoginRequest {

    @Size(max = 128, message = "账号长度不正确")
    @Schema(description = "邮箱或登录用户名")
    private String account;

    /**
     * 兼容旧客户端，account 为空时使用该字段。
     */
    @Size(max = 128, message = "邮箱长度不正确")
    @Schema(description = "邮箱（兼容字段，建议使用 account）", deprecated = true)
    private String email;

    @NotBlank(message = "密码不能为空")
    private String password;
}
