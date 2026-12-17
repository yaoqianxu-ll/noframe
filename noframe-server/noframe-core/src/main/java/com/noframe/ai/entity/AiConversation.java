package com.noframe.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * AI 对话会话。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_conversation")
public class AiConversation extends BaseEntity {

    private Long userId;

    private String title;

    private String summary;

    private Integer messageCount;

    private LocalDateTime lastMessageAt;
}
