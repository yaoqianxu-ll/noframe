package com.noframe.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 管理端审核通知（文章 / 头像 / 评论待审核、用户注册）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_admin_notification")
public class AdminNotification extends BaseEntity {

    private Long userId;

    /** ARTICLE_REVIEW / AVATAR_REVIEW / COMMENT_REVIEW / USER_REGISTER */
    private String type;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    /** 点击通知跳转的管理端路由 */
    private String link;

    private Integer readStatus;

    private LocalDateTime readTime;
}
