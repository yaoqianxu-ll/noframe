package com.noframe.ai.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 语义检索结果。
 */
@Data
@Schema(description = "语义检索结果")
public class AiSearchResultVO {

    private String chunkId;

    private String type;

    private Long id;

    private String title;

    private String slug;

    private String heading;

    private String snippet;

    private String url;

    private Long viewCount;
}
