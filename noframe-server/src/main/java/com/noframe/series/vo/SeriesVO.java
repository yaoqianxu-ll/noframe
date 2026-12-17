package com.noframe.series.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 专栏 VO。
 */
@Data
@Schema(description = "专栏")
public class SeriesVO {

    private Long id;

    private String title;

    private String slug;

    private String description;

    private String cover;

    private Integer sort;

    /** 1 展示，0 隐藏 */
    private Integer status;

    /** 该专栏下已发布文章数 */
    private Long articleCount;

    private LocalDateTime createTime;
}
