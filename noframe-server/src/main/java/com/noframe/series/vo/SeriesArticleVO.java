package com.noframe.series.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 专栏内文章条目 VO。
 */
@Data
@Schema(description = "专栏文章")
public class SeriesArticleVO {

    private Long id;

    private String title;

    private String slug;

    private String summary;

    private String cover;

    private LocalDateTime publishTime;

    private Long viewCount;

    /** 专栏内排序（升序） */
    private Integer seriesSort;
}
