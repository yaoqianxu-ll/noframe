package com.noframe.site.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Banner VO。
 */
@Data
@Schema(description = "Banner")
public class BannerVO {

    private Long id;

    private String title;

    private String subtitle;

    private String imageUrl;

    private String mobileImageUrl;

    private String linkUrl;

    private String linkTarget;

    private String position;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer sort;

    private Integer status;

    private Long clickCount;

    private LocalDateTime createTime;
}
