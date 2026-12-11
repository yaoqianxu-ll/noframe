package com.noframe.chat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 聊天室 VO。
 */
@Data
@Schema(description = "聊天室")
public class ChatRoomVO {

    private Long id;

    private String name;

    private String displayName;

    private String avatar;

    private String displayAvatar;

    private String type;

    private Long ownerId;

    private String notice;

    private Integer memberCount;

    private Integer onlineCount;

    private Long lastMessageId;

    private String lastMessagePreview;

    private LocalDateTime lastMessageTime;

    private Long unreadCount;

    private List<ChatMemberVO> members;

    private LocalDateTime createTime;
}
