package com.noframe.note.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 知识笔记。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_note")
public class BlogNote extends BaseEntity {

    private String title;

    private String slug;

    private String summary;

    private String content;

    private Long categoryId;

    /** 0 草稿，1 已发布 */
    private Integer status;

    private Long viewCount;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private LocalDateTime publishTime;
}
