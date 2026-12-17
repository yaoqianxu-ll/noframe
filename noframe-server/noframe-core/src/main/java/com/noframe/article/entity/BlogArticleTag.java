package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章-标签关联。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_tag")
public class BlogArticleTag extends BaseEntity {

    private Long articleId;

    private Long tagId;
}
