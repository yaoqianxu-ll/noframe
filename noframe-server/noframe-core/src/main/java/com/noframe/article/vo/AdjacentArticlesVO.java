package com.noframe.article.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 文章上一篇 / 下一篇导航 VO。
 * prev 为更早发布的一篇，next 为更晚发布的一篇，不存在时为 null。
 */
@Data
@Schema(description = "文章上下篇导航")
public class AdjacentArticlesVO {

    private ArticleVO prev;

    private ArticleVO next;
}
