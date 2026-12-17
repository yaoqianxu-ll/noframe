package com.noframe.guestbook.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 留言板新留言邮件通知事件，经 RabbitMQ 异步发送给管理员。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuestbookMailEvent {

    private Long guestbookId;

    private Long userId;

    private String nickname;

    private String content;
}
