package com.noframe.subscription.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 当前用户对某个专栏 / 标签的订阅状态。
 */
@Data
@Schema(description = "订阅状态")
public class SubscriptionStatusVO {

    @Schema(description = "当前用户是否已订阅")
    private boolean subscribed;

    @Schema(description = "该目标的订阅者总数")
    private long subscriberCount;
}
