package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 多轮对话历史消息。
 */
@Data
@Schema(description = "对话历史消息")
public class AiHistoryMessage {

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "user|assistant", message = "角色只能是 user 或 assistant")
    private String role;

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 4000, message = "单条历史消息过长")
    private String content;
}
