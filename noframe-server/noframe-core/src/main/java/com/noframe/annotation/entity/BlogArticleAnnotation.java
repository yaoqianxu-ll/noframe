package com.noframe.annotation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章划线批注（个人可见）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_annotation")
public class BlogArticleAnnotation extends BaseEntity {

    private Long articleId;

    private Long userId;

    /** 选中的原文片段 */
    private String quote;

    /** 选区起点（正文 textContent 字符偏移，含） */
    private Integer startOffset;

    /** 选区终点（正文 textContent 字符偏移，不含） */
    private Integer endOffset;

    /** 批注内容，为空表示纯划线 */
    private String note;
}
