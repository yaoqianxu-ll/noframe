package com.noframe.adminmenu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 管理端菜单新增 / 编辑请求。
 */
@Data
@Schema(description = "后台菜单数据")
public class AdminMenuRequest {

    /**
     * 父级菜单 ID，为空表示顶级菜单。
     */
    private Long parentId;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 32, message = "菜单名称不能超过32个字符")
    private String label;

    /**
     * 前端路由 name；为空表示分组菜单（不跳转）。
     */
    @Size(max = 64, message = "路由标识过长")
    @Pattern(regexp = "^[a-z0-9-]*$", message = "路由标识只能包含小写字母、数字和连字符")
    private String routeName;

    @Size(max = 64, message = "图标标识过长")
    private String icon;

    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status;
}
