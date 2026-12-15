package com.noframe.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章阅读进度上报请求。
 */
@Data
@Schema(description = "文章阅读进度")
public class ArticleReadRequest {

    @NotBlank(message = "阅读会话不能为空")
    @Size(max = 64, message = "阅读会话 ID 过长")
    private String sessionId;

    @NotNull(message = "阅读时长不能为空")
    @Min(value = 0, message = "阅读时长不能为负数")
    @Max(value = 86400, message = "阅读时长超出范围")
    private Integer durationSeconds;

    @NotNull(message = "阅读进度不能为空")
    @Min(value = 0, message = "阅读进度不能小于 0")
    @Max(value = 100, message = "阅读进度不能大于 100")
    private Integer progress;
}
