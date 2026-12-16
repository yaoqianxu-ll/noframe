package com.noframe.ai.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * AI 对话消息。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("ai_message")
public class AiMessage extends BaseEntity {

    private Long conversationId;

    private Long userId;

    /** USER / ASSISTANT */
    private String role;

    private String content;

    private String sourcesJson;

    private String model;
}
