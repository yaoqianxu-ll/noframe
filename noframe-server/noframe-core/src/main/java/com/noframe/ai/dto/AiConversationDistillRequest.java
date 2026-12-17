package com.noframe.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 把 AI 对话整理为草稿的请求。
 */
@Data
public class AiConversationDistillRequest {

    @NotBlank(message = "草稿类型不能为空")
    @Pattern(regexp = "note|article", message = "草稿类型只能是 note 或 article")
    private String type;

    @Size(max = 200, message = "标题不能超过200个字符")
    private String title;

    private Long categoryId;
}
