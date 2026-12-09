package com.noframe.category.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 分类新增 / 编辑请求。
 */
@Data
@Schema(description = "分类数据")
public class CategoryRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 64, message = "分类名称不能超过64个字符")
    private String name;

    @Size(max = 128, message = "Slug 不能超过128个字符")
    @Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug 只能包含小写字母、数字与中划线")
    private String slug;

    @Size(max = 500, message = "分类描述不能超过500个字符")
    private String description;

    @NotBlank(message = "分类类型不能为空")
    @Pattern(regexp = "ARTICLE|NOTE", message = "分类类型不正确")
    private String type;

    private Integer sort;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status;
}
