package com.noframe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 两步验证邮箱找回：发送验证码请求。
 */
@Data
public class TwoFactorRecoverySendRequest {

    @NotBlank(message = "登录挑战已失效，请重新登录")
    private String challengeToken;
}
