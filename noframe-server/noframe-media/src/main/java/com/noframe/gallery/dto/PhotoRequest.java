package com.noframe.gallery.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台添加 / 编辑照片请求。
 */
@Data
@Schema(description = "照片请求")
public class PhotoRequest {

    @NotBlank(message = "照片地址不能为空")
    @Size(max = 500, message = "照片地址不能超过 500 个字符")
    private String url;

    @Size(max = 255, message = "照片说明不能超过 255 个字符")
    private String caption;

    private Integer sort;
}
