package com.noframe.gallery.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 相册详情（含照片列表）。
 */
@Data
@Schema(description = "相册详情")
public class AlbumDetailVO {

    private Long id;

    private String title;

    private String slug;

    private String description;

    private String cover;

    private Integer sort;

    /** 相册照片数量 */
    private Long photoCount;

    private LocalDateTime createTime;

    private List<PhotoVO> photos;
}
