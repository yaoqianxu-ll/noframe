package com.noframe.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 导航菜单排序请求。
 */
@Data
@Schema(description = "导航菜单排序")
public class NavMenuSortRequest {

    @NotEmpty(message = "排序列表不能为空")
    private List<Long> ids;
}
