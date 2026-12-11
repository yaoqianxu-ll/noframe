package com.noframe.chat.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 聊天室成员。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_room_member")
public class ChatRoomMember extends BaseEntity {

    private Long roomId;

    private Long userId;

    /** OWNER / ADMIN / MEMBER */
    private String role;

    private Long lastReadMessageId;

    private LocalDateTime joinTime;

    /** 1 在群，0 已退群 */
    private Integer status;
}
