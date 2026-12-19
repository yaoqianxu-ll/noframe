package com.noframe.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章级 AI 审稿请求：标题与正文必填，摘要 / SEO 信息可选。
 */
@Data
@Schema(description = "文章级 AI 审稿请求")
public class ArticleReviewRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过200个字符")
    @Schema(description = "文章标题")
    private String title;

    @NotBlank(message = "正文不能为空")
    @Size(max = 100000, message = "正文内容过长")
    @Schema(description = "文章正文")
    private String content;

    @Size(max = 500, message = "摘要不能超过500个字符")
    @Schema(description = "文章摘要（可选）")
    private String summary;

    @Size(max = 500, message = "SEO 标题不能超过500个字符")
    @Schema(description = "SEO 标题（可选）")
    private String seoTitle;

    @Size(max = 500, message = "SEO 描述不能超过500个字符")
    @Schema(description = "SEO 描述（可选）")
    private String seoDescription;
}
