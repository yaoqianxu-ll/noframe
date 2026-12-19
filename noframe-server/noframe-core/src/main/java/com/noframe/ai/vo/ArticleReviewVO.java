package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 文章级 AI 审稿结果：总分、四个维度分、问题列表与整体评价。
 */
@Data
@Schema(description = "文章级 AI 审稿结果")
public class ArticleReviewVO {

    @Schema(description = "总分（0-100）")
    private int score;

    @Schema(description = "各维度分数")
    private DimensionsVO dimensions;

    @Schema(description = "问题列表（最多 20 条，按严重程度排序）")
    private List<IssueVO> issues;

    @Schema(description = "整体评价（不超过 500 字）")
    private String summary;

    /**
     * 四个维度的 0-100 分数。
     */
    @Data
    @Schema(description = "审稿各维度分数")
    public static class DimensionsVO {

        @Schema(description = "标题吸引力与准确性（0-100）")
        private int title;

        @Schema(description = "SEO 关键词覆盖度（0-100）")
        private int seo;

        @Schema(description = "可读性：句子长度、段落结构、术语解释（0-100）")
        private int readability;

        @Schema(description = "错别字与表达式准确性（0-100）")
        private int typos;
    }

    /**
     * 单条审稿问题。
     */
    @Data
    @Schema(description = "审稿问题条目")
    public static class IssueVO {

        @Schema(description = "问题类型：TYPO / TITLE / SEO / READABILITY", allowableValues = {
                "TYPO", "TITLE", "SEO", "READABILITY"})
        private String type;

        @Schema(description = "严重程度：HIGH / MEDIUM / LOW", allowableValues = {"HIGH", "MEDIUM", "LOW"})
        private String severity;

        @Schema(description = "引用的原文片段")
        private String quote;

        @Schema(description = "问题说明")
        private String message;

        @Schema(description = "修改建议")
        private String suggestion;
    }
}
