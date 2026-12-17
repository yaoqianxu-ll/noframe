package com.noframe.series.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 专栏详情 VO：专栏信息 + 文章列表。
 */
@Data
@Schema(description = "专栏详情")
public class SeriesDetailVO {

    private SeriesVO series;

    private List<SeriesArticleVO> articles;
}
