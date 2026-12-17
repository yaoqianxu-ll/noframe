package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 两步验证启用结果，仅本次返回恢复码明文。
 */
@Data
@AllArgsConstructor
@Schema(description = "两步验证启用结果")
public class TwoFactorEnableVO {

    @Schema(description = "恢复码，每码仅可使用一次，请妥善保存")
    private List<String> recoveryCodes;
}
