package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章 AI 摘要与标签建议请求：根据标题和正文生成写作辅助内容。
 */
@Data
@Schema(description = "文章 AI 摘要与标签建议请求")
public class ArticleAssistRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过200个字符")
    @Schema(description = "文章标题")
    private String title;

    @NotBlank(message = "正文不能为空")
    @Size(max = 100000, message = "正文内容过长")
    @Schema(description = "文章正文")
    private String content;
}
