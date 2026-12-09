package com.noframe.project.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 个人作品。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_project")
public class BlogProject extends BaseEntity {

    private String title;

    private String slug;

    private String summary;

    private String cover;

    private String content;

    /** 技术栈，逗号分隔 */
    private String techStack;

    private String githubUrl;

    private String demoUrl;

    /** 0 草稿，1 已发布 */
    private Integer status;

    private Integer isFeatured;

    private Integer sort;

    private Long viewCount;
}
