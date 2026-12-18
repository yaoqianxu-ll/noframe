package com.noframe.question.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提问请求（支持匿名，昵称选填）。
 */
@Data
@Schema(description = "匿名提问")
public class CreateQuestionRequest {

    @NotBlank(message = "提问内容不能为空")
    @Size(min = 1, max = 500, message = "提问内容长度需在 1 到 500 个字符之间")
    private String content;

    @Size(max = 30, message = "昵称长度不能超过 30 个字符")
    private String nickname;
}
