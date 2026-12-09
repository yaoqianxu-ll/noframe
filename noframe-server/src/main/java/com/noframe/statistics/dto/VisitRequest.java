package com.noframe.statistics.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 访问上报请求。
 */
@Data
@Schema(description = "访问上报")
public class VisitRequest {

    @NotBlank(message = "访问路径不能为空")
    @Size(max = 255, message = "访问路径过长")
    private String path;

    @Pattern(regexp = "home|article|works|lab|notes|about|search|other", message = "页面类型不正确")
    private String pageType = "other";

    private Long articleId;
}
