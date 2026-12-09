package com.noframe.laboratory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 实验室项目。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_lab")
public class BlogLab extends BaseEntity {

    private String title;

    private String slug;

    private String summary;

    private String cover;

    private String content;

    private String category;

    private String techStack;

    private String demoUrl;

    /** 0 草稿，1 已发布 */
    private Integer status;

    private Integer sort;

    private Long viewCount;
}
