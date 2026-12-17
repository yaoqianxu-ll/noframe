package com.noframe.gallery.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 照片。
 */
@Data
@Schema(description = "照片")
public class PhotoVO {

    private Long id;

    private String url;

    private String caption;

    private Integer sort;
}
