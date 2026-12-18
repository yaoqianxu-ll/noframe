package com.noframe.question.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 站长回答请求。
 */
@Data
@Schema(description = "站长回答")
public class AnswerQuestionRequest {

    @NotBlank(message = "回答内容不能为空")
    @Size(min = 1, max = 1000, message = "回答内容长度需在 1 到 1000 个字符之间")
    private String content;
}
