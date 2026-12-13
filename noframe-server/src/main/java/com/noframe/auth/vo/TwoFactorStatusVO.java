package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 两步验证状态。
 */
@Data
@AllArgsConstructor
@Schema(description = "两步验证状态")
public class TwoFactorStatusVO {

    @Schema(description = "是否已启用")
    private boolean enabled;

    @Schema(description = "剩余恢复码数量")
    private int recoveryCodesRemaining;
}
