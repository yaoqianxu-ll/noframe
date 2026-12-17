package com.noframe.gallery.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 相册中的照片。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_photo")
public class BlogPhoto extends BaseEntity {

    private Long albumId;

    private String url;

    private String caption;

    /** 排序值（升序） */
    private Integer sort;
}
