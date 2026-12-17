package com.noframe.gallery.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台新建 / 编辑相册请求。
 */
@Data
@Schema(description = "相册请求")
public class AlbumRequest {

    @NotBlank(message = "相册名称不能为空")
    @Size(max = 128, message = "相册名称不能超过 128 个字符")
    private String title;

    @Size(max = 128, message = "Slug 不能超过 128 个字符")
    private String slug;

    @Size(max = 500, message = "相册简介不能超过 500 个字符")
    private String description;

    @Size(max = 500, message = "封面地址不能超过 500 个字符")
    private String cover;

    private Integer sort;

    @Min(value = 0, message = "状态取值只能是 0 或 1")
    @Max(value = 1, message = "状态取值只能是 0 或 1")
    private Integer status;
}
