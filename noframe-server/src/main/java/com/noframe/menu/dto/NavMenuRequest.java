package com.noframe.menu.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 导航菜单新增 / 编辑请求。
 */
@Data
@Schema(description = "导航菜单数据")
public class NavMenuRequest {

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 32, message = "菜单名称不能超过32个字符")
    private String label;

    @NotBlank(message = "跳转地址不能为空")
    @Size(max = 255, message = "跳转地址过长")
    @Pattern(regexp = "^(/|https?://|mailto:).*$", message = "跳转地址需以 /、http(s):// 或 mailto: 开头")
    private String path;

    @Size(max = 64, message = "图标标识过长")
    private String icon;

    /** 导航分组：main 主站 / explore 探索 */
    @Pattern(regexp = "^(main|explore)$", message = "导航分组不正确")
    private String groupName;

    @Min(value = 0, message = "排序值不能小于0")
    private Integer sort;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status;
}
