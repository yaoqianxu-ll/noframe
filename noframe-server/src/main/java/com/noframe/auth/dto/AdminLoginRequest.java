package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端账号密码登录请求。
 */
@Data
@Schema(description = "管理端登录")
public class AdminLoginRequest {

    @NotBlank(message = "账号不能为空")
    @Size(max = 64, message = "账号过长")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;
}
