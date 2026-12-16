package com.noframe.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 重命名 AI 会话请求。
 */
@Data
public class AiConversationUpdateRequest {

    @NotBlank(message = "会话标题不能为空")
    @Size(max = 200, message = "会话标题不能超过200个字符")
    private String title;
}
