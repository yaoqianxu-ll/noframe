package com.noframe.gallery.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 相册列表项（前台展示 / 后台列表共用）。
 */
@Data
@Schema(description = "相册")
public class AlbumVO {

    private Long id;

    private String title;

    private String slug;

    private String description;

    private String cover;

    private Integer sort;

    /** 1 展示，0 隐藏 */
    private Integer status;

    /** 相册照片数量 */
    private Long photoCount;

    private LocalDateTime createTime;
}
