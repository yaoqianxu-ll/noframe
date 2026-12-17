package com.noframe.notification.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户邮件通知事件：审核结果、站长回复等，经 RabbitMQ 异步发送。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserMailEvent {

    private String to;

    /** REVIEW_RESULT（审核结果）/ GUESTBOOK_REPLY（留言收到站长回复） */
    private String type;

    private String nickname;

    /** 内容类型描述：评论 / 留言 */
    private String kind;

    /** 目标标题：文章标题或「留言板」 */
    private String targetTitle;

    /** 评论 / 留言摘要 */
    private String excerpt;

    /** 审核是否通过（REVIEW_RESULT 使用） */
    private Boolean passed;

    /** 审核备注（可选） */
    private String remark;

    /** 站长回复内容（GUESTBOOK_REPLY 使用） */
    private String replyContent;

    /** 站内跳转路径 */
    private String link;
}
