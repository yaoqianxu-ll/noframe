package com.noframe.search.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 全站检索结果。
 */
@Data
@Schema(description = "全站检索结果")
public class SearchResultVO {

    @Schema(description = "内容类型：ARTICLE / NOTE / PROJECT")
    private String type;

    private Long id;

    private String title;

    private String summary;

    private String slug;

    private String cover;

    private String categoryName;

    private List<String> tags;

    private String authorName;

    private LocalDateTime publishTime;

    private Long viewCount;

    /** 标题高亮，命中词以 [[H]]、[[/H]] 包裹 */
    private String highlightTitle;

    /** 摘要高亮 */
    private String highlightSummary;

    /** 正文片段高亮 */
    private String highlightContent;
}
