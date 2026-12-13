package com.noframe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端两步验证登录请求。
 */
@Data
public class TwoFactorLoginRequest {

    @NotBlank(message = "登录挑战已失效，请重新登录")
    private String challengeToken;

    @NotBlank(message = "请输入动态码")
    @Size(max = 32, message = "动态码格式不正确")
    private String code;
}
