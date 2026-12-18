package com.noframe.annotation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改批注内容请求。
 */
@Data
@Schema(description = "修改批注内容")
public class AnnotationNoteRequest {

    @Size(max = 1000, message = "批注内容不能超过 1000 个字符")
    @Schema(description = "批注内容，可空表示纯划线")
    private String note;
}
