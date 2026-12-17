package com.noframe.chat.dto;

import lombok.Data;

/**
 * WebSocket CHAT_SEND 数据。
 */
@Data
public class ChatSendPayload {

    private Long roomId;

    private String msgType;

    private String content;

    private Long articleId;

    private String clientMsgId;

    private String extra;
}
