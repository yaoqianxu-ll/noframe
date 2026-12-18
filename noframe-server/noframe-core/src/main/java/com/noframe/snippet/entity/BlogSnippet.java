package com.noframe.snippet.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 代码片段。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_snippet")
public class BlogSnippet extends BaseEntity {

    private String title;

    private String description;

    private String language;

    private String code;

    /** 标签（逗号分隔） */
    private String tags;

    /** 1 公开，0 隐藏 */
    private Integer isPublic;
}
