package com.noframe.gallery.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 相册。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_album")
public class BlogAlbum extends BaseEntity {

    private String title;

    private String slug;

    private String description;

    private String cover;

    /** 排序值（升序） */
    private Integer sort;

    /** 1 展示，0 隐藏 */
    private Integer status;
}
