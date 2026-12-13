package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 两步验证邮箱找回验证码发送结果。
 */
@Data
@AllArgsConstructor
@Schema(description = "两步验证邮箱找回验证码发送结果")
public class TwoFactorRecoverySendVO {

    @Schema(description = "验证码接收邮箱（已脱敏）")
    private String maskedEmail;
}
