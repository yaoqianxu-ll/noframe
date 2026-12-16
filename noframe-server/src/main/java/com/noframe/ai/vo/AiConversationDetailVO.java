package com.noframe.ai.vo;

import lombok.Data;

import java.util.List;

/**
 * AI 会话详情。
 */
@Data
public class AiConversationDetailVO {

    private AiConversationVO conversation;

    private List<AiMessageVO> messages;
}
