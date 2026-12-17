package com.noframe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 两步验证邮箱找回：校验验证码并关闭两步验证。
 */
@Data
public class TwoFactorRecoveryVerifyRequest {

    @NotBlank(message = "登录挑战已失效，请重新登录")
    private String challengeToken;

    @NotBlank(message = "请输入邮箱验证码")
    @Size(max = 16, message = "验证码格式不正确")
    private String code;
}
