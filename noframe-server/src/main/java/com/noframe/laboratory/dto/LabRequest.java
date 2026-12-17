package com.noframe.laboratory.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 实验室项目新增 / 编辑请求。
 */
@Data
@Schema(description = "实验室项目数据")
public class LabRequest {

    @NotBlank(message = "实验名称不能为空")
    @Size(max = 200, message = "实验名称不能超过200个字符")
    private String title;

    @Size(max = 200, message = "Slug 不能超过200个字符")
    @Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug 只能包含小写字母、数字与中划线")
    private String slug;

    @Size(max = 500, message = "实验简介不能超过500个字符")
    private String summary;

    @Size(max = 500, message = "封面地址过长")
    private String cover;

    private String content;

    @Size(max = 64, message = "实验分类不能超过64个字符")
    private String category;

    private List<String> techStack;

    @Size(max = 500, message = "演示地址过长")
    private String demoUrl;

    /** EXTERNAL / HTML / WASM */
    @Size(max = 20, message = "运行方式不正确")
    private String runtime;

    /** HTML / WASM 模式的可玩化配置 */
    private LabDemoConfig demo;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status = 0;

    private Integer sort;
}
