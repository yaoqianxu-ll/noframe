package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章版本快照。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_version")
public class BlogArticleVersion extends BaseEntity {

    private Long articleId;

    private Integer versionNo;

    private String title;

    private String subtitle;

    private String slug;

    private String cover;

    private String summary;

    private String content;

    private Long categoryId;

    /** 标签 ID 列表，英文逗号分隔 */
    private String tagIds;

    private Integer isTop;

    private Integer isRecommend;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private Integer status;

    private Integer reviewStatus;

    private Long editorId;

    private String changeSummary;
}
