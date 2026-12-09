package com.noframe.project.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 作品新增 / 编辑请求。
 */
@Data
@Schema(description = "作品数据")
public class ProjectRequest {

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 200, message = "项目名称不能超过200个字符")
    private String title;

    @Size(max = 200, message = "Slug 不能超过200个字符")
    @Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug 只能包含小写字母、数字与中划线")
    private String slug;

    @Size(max = 500, message = "项目简介不能超过500个字符")
    private String summary;

    @Size(max = 500, message = "封面地址过长")
    private String cover;

    private String content;

    private List<String> techStack;

    @Size(max = 500, message = "GitHub 地址过长")
    private String githubUrl;

    @Size(max = 500, message = "演示地址过长")
    private String demoUrl;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status = 0;

    @Min(value = 0, message = "精选值不正确")
    @Max(value = 1, message = "精选值不正确")
    private Integer isFeatured = 0;

    private Integer sort;

    private List<Long> tagIds;
}
