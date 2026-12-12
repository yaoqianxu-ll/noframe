package com.noframe.chat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天室成员 VO。
 */
@Data
@Schema(description = "聊天室成员")
public class ChatMemberVO {

    private Long userId;

    private String nickname;

    private String username;

    private String avatar;

    private String role;

    private Boolean online;

    /** 最后一次在线时间；当前在线时为 null */
    private LocalDateTime lastOnlineTime;

    private Long lastReadMessageId;

    private LocalDateTime joinTime;

    private LocalDateTime readTime;
}
