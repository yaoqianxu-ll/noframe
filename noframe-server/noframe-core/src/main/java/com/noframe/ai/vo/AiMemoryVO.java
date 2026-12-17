package com.noframe.ai.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 长期记忆。
 */
@Data
public class AiMemoryVO {

    private Long id;

    private String category;

    private String content;

    private Long sourceConversationId;

    private Boolean enabled;

    private LocalDateTime lastUsedAt;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
