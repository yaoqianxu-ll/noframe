package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 站内 AI 问答请求。
 */
@Data
@Schema(description = "站内 AI 问答请求")
public class AiAskRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 1000, message = "问题不能超过1000个字符")
    private String question;

    @Valid
    @Size(max = 20, message = "历史消息过多")
    private List<AiHistoryMessage> history;

    @Positive(message = "会话 ID 不正确")
    private Long conversationId;

    @Valid
    @Schema(description = "技能选择等对话上下文")
    private AiAskMetadata metadata;

    @Schema(description = "是否开启深度思考（使用推理模型）")
    private Boolean thinking;
}
