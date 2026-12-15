package com.noframe.article.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章版本 VO。
 */
@Data
@Schema(description = "文章版本")
public class ArticleVersionVO {

    private Long id;

    private Long articleId;

    private Integer versionNo;

    private String title;

    private String subtitle;

    private String slug;

    private String cover;

    private String summary;

    private String content;

    private Long categoryId;

    private List<Long> tagIds;

    private Integer isTop;

    private Integer isRecommend;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private Integer status;

    private Integer reviewStatus;

    private Long editorId;

    private String editorName;

    private String changeSummary;

    private LocalDateTime createTime;

    /** 列表接口不返回正文，详情接口返回 */
    private Boolean hasContent;
}
