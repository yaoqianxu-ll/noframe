package com.noframe.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * AI 长期记忆。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_memory")
public class AiMemory extends BaseEntity {

    private Long userId;

    /** PREFERENCE / AGREEMENT / FACT */
    private String category;

    private String content;

    private Long sourceConversationId;

    private Integer enabled;

    private LocalDateTime lastUsedAt;
}
