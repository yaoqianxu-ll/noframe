package com.noframe.adminmenu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 管理端菜单排序请求（同一父级下的 ids 顺序）。
 */
@Data
@Schema(description = "后台菜单排序")
public class AdminMenuSortRequest {

    @NotEmpty(message = "排序列表不能为空")
    private List<Long> ids;
}
