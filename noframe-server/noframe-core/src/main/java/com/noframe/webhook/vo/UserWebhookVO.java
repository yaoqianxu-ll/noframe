package com.noframe.webhook.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Webhook 配置视图（不回显签名密钥）。
 */
@Data
public class UserWebhookVO {

    private Long id;

    private String type;

    private String url;

    private boolean secretSet;

    private boolean enabled;

    private LocalDateTime lastPushTime;

    private Integer lastPushStatus;
}
