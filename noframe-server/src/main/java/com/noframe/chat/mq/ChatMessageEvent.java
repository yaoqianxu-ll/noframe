package com.noframe.chat.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 聊天消息落库事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageEvent {

    private Long roomId;

    private Long senderId;

    private String msgType;

    private String content;

    private Long articleId;

    private String clientMsgId;

    private String extra;
}
