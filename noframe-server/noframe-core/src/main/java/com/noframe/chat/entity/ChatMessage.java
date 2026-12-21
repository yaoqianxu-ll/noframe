package com.noframe.chat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天消息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_message")
public class ChatMessage extends BaseEntity {

    private Long roomId;

    private Long senderId;

    /** TEXT / IMAGE / ARTICLE / PROFILE_CARD / VOICE / VIDEO / LOCATION / SYSTEM */
    private String msgType;

    private String content;

    private Long articleId;

    private String clientMsgId;

    private String extra;
}
