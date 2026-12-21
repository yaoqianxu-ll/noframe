package com.noframe.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户通知。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notification")
public class SysNotification extends BaseEntity {

    private Long userId;

    /** SYSTEM / ANNOUNCEMENT / ARTICLE_REVIEW / ARTICLE_COLLAB / CHAT_INVITE / ARTICLE_SHARE / PROFILE_CARD_SHARE */
    private String type;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    private String link;

    private Integer readStatus;

    private LocalDateTime readTime;

    /** 0 未处理，1 已接受，2 已拒绝 */
    private Integer actionStatus;
}
