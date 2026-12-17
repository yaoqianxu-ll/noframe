package com.noframe.chat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 聊天室。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_room")
public class ChatRoom extends BaseEntity {

    private String name;

    private String avatar;

    /** GROUP / PRIVATE */
    private String type;

    private Long ownerId;

    /** 私聊唯一键：min(userId):max(userId)，群聊为空 */
    private String privateKey;

    private String notice;

    private Integer memberCount;

    private Long lastMessageId;

    private String lastMessagePreview;

    private LocalDateTime lastMessageTime;

    /** 1 正常，0 已解散 */
    private Integer status;
}
