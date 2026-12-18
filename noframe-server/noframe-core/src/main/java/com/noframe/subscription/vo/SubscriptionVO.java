package com.noframe.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 我的订阅列表项。
 */
@Data
@Schema(description = "订阅项")
public class SubscriptionVO {

    private Long id;

    @Schema(description = "订阅目标类型：SERIES 专栏 / TAG 标签")
    private String targetType;

    private Long targetId;

    @Schema(description = "专栏标题 / 标签名")
    private String targetName;

    @Schema(description = "专栏 Slug / 标签 Slug")
    private String targetSlug;

    private LocalDateTime createTime;
}
