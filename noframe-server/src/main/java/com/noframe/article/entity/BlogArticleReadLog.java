package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章阅读记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_read_log")
public class BlogArticleReadLog extends BaseEntity {

    private Long articleId;

    private Long userId;

    private String sessionId;

    private Integer durationSeconds;

    private Integer progress;

    private Integer completed;
}
