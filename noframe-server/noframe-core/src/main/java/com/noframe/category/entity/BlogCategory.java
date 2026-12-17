package com.noframe.category.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 内容分类（文章 / 笔记共用）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_category")
public class BlogCategory extends BaseEntity {

    private String name;

    private String slug;

    private String description;

    /** ARTICLE / NOTE */
    private String type;

    private Integer sort;

    private Integer status;
}
