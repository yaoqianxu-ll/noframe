package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 文章 AI 摘要与标签建议返回结果。
 */
@Data
@Schema(description = "文章 AI 摘要与标签建议")
public class ArticleAssistVO {

    @Schema(description = "文章摘要")
    private String summary;

    @Schema(description = "SEO 描述")
    private String seoDescription;

    @Schema(description = "SEO 关键词（英文逗号分隔）")
    private String seoKeywords;

    @Schema(description = "标签建议")
    private List<String> tags;
}
