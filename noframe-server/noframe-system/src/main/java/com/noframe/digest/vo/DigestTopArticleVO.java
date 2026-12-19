package com.noframe.digest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 站长日报中的热门文章条目（同时用于 top_articles JSON 序列化）。
 */
@Data
@Schema(description = "热门文章条目")
public class DigestTopArticleVO {

    @Schema(description = "文章 ID")
    private Long id;

    @Schema(description = "文章标题")
    private String title;

    @Schema(description = "累计浏览量")
    private Long viewCount;
}
