package com.noframe.subscription.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 专栏 / 标签订阅关系。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_subscription")
public class BlogSubscription extends BaseEntity {

    private Long userId;

    /** 订阅目标类型：SERIES 专栏 / TAG 标签，取值见 SubscriptionTargetType */
    private String targetType;

    /** 订阅目标 ID（专栏 ID 或标签 ID） */
    private Long targetId;
}
