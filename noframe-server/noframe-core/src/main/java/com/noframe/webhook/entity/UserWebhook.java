package com.noframe.webhook.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户文章推送 Webhook 配置。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user_webhook")
public class UserWebhook extends BaseEntity {

    private Long userId;

    /** FEISHU / DINGTALK */
    private String type;

    private String webhookUrl;

    /** 机器人签名密钥，可为空 */
    private String secret;

    /** 1 启用，0 停用 */
    private Integer enabled;

    private LocalDateTime lastPushTime;

    /** 1 成功，0 失败 */
    private Integer lastPushStatus;
}
