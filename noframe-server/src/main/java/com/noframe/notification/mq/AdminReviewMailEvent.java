package com.noframe.notification.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 管理端审核邮件通知事件：经 RabbitMQ 异步发送到管理员绑定邮箱。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminReviewMailEvent {

    /** 业务类型：ARTICLE_REVIEW / AVATAR_REVIEW / COMMENT_REVIEW / GUESTBOOK_REVIEW / FRIENDLINK_REVIEW */
    private String type;

    private String title;

    private String content;

    /** 管理端跳转路由，例如 /content/reviews */
    private String link;
}
