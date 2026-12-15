package com.noframe.newsletter.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Newsletter 订阅者。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("newsletter_subscriber")
public class NewsletterSubscriber extends BaseEntity {

    private Long userId;

    private String email;

    /** 1 订阅中，0 已退订 */
    private Integer status;

    private String unsubscribeToken;

    private LocalDateTime subscribeTime;

    private LocalDateTime unsubscribeTime;
}
