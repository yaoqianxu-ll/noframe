package com.noframe.inspiration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 灵感转为文章请求。
 */
@Data
@Schema(description = "灵感转为文章请求")
public class InspirationConvertRequest {

    @Schema(description = "文章 ID（可空）")
    private Long articleId;
}
