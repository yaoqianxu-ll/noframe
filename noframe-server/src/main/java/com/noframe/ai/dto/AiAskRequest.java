package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 站内 AI 问答请求。
 */
@Data
@Schema(description = "站内 AI 问答请求")
public class AiAskRequest {

    @NotBlank(message = "问题不能为空")
    @Size(max = 500, message = "问题不能超过500个字符")
    private String question;
}
