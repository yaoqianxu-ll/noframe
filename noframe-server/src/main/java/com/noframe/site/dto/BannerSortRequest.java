package com.noframe.site.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * Banner 拖拽排序请求。
 */
@Data
@Schema(description = "Banner 排序")
public class BannerSortRequest {

    @NotEmpty(message = "排序列表不能为空")
    private List<Long> ids;
}
