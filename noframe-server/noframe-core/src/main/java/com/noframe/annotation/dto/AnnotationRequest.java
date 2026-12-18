package com.noframe.annotation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建划线批注请求。
 */
@Data
@Schema(description = "新建划线批注")
public class AnnotationRequest {

    @NotBlank(message = "选中的原文片段不能为空")
    @Size(max = 500, message = "选中的原文片段不能超过 500 个字符")
    private String quote;

    @NotNull(message = "选区起点不能为空")
    @Min(value = 0, message = "选区起点不能小于 0")
    @Schema(description = "选区起点（正文 textContent 字符偏移，含）")
    private Integer startOffset;

    @NotNull(message = "选区终点不能为空")
    @Min(value = 0, message = "选区终点不能小于 0")
    @Schema(description = "选区终点（正文 textContent 字符偏移，不含）")
    private Integer endOffset;

    @Size(max = 1000, message = "批注内容不能超过 1000 个字符")
    @Schema(description = "批注内容，可空表示纯划线")
    private String note;
}
