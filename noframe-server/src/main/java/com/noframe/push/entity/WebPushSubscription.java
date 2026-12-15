package com.noframe.push.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Web Push 浏览器订阅。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_web_push_subscription")
public class WebPushSubscription extends BaseEntity {

    private Long userId;

    private String endpoint;

    private String endpointHash;

    private String p256dh;

    private String auth;

    private String userAgent;

    /** 1 有效，0 失效 */
    private Integer status;

    private LocalDateTime lastSuccessTime;
}
