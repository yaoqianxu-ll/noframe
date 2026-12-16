package com.noframe.ai.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 会话摘要。
 */
@Data
public class AiConversationVO {

    private Long id;

    private String title;

    private String summary;

    private Integer messageCount;

    private LocalDateTime lastMessageAt;

    private LocalDateTime updateTime;
}
