package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章协作者。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_collaborator")
public class BlogArticleCollaborator extends BaseEntity {

    private Long articleId;

    private Long userId;

    /** OWNER 所有者 / EDITOR 协作者 */
    private String role;
}
