package com.noframe.chat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息 VO。
 */
@Data
@Schema(description = "聊天消息")
public class ChatMessageVO {

    private Long id;

    private Long roomId;

    private Long senderId;

    private String senderNickname;

    private String senderAvatar;

    private String msgType;

    private String content;

    private Long articleId;

    private String articleTitle;

    private String articleSummary;

    private String articleCover;

    private String articleSlug;

    /** PROFILE_CARD 消息携带的名片信息 */
    private Long cardUserId;

    private String cardNickname;

    private String cardUsername;

    private String cardAvatar;

    private String cardBio;

    private String clientMsgId;

    private String extra;

    private LocalDateTime createTime;
}
