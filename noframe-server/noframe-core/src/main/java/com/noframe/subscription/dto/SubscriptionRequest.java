package com.noframe.subscription.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 订阅 / 取消订阅请求体。
 */
@Data
@Schema(description = "订阅请求")
public class SubscriptionRequest {

    @NotBlank(message = "订阅目标类型不能为空")
    @Pattern(regexp = "SERIES|TAG", message = "订阅目标类型仅支持 SERIES 或 TAG")
    @Schema(description = "订阅目标类型：SERIES 专栏 / TAG 标签", example = "SERIES")
    private String targetType;

    @NotNull(message = "订阅目标 ID 不能为空")
    @Positive(message = "订阅目标 ID 不合法")
    @Schema(description = "订阅目标 ID（专栏 ID 或标签 ID）", example = "1")
    private Long targetId;
}
