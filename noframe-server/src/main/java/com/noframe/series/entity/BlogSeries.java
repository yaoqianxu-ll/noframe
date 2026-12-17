package com.noframe.series.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章专栏（系列）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_series")
public class BlogSeries extends BaseEntity {

    private String title;

    private String slug;

    private String description;

    private String cover;

    private Integer sort;

    /** 1 展示，0 隐藏 */
    private Integer status;
}
