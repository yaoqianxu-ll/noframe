package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 两步验证初始化信息。
 */
@Data
@AllArgsConstructor
@Schema(description = "两步验证初始化信息")
public class TwoFactorSetupVO {

    @Schema(description = "Base32 密钥（手动录入用）")
    private String secret;

    @Schema(description = "otpauth URI（用于生成二维码）")
    private String otpauthUri;

    @Schema(description = "签发方")
    private String issuer;

    @Schema(description = "账号标识")
    private String account;
}
