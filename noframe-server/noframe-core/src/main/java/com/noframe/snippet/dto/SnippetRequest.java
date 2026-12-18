package com.noframe.snippet.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 代码片段新增 / 编辑请求。
 */
@Data
@Schema(description = "代码片段数据")
public class SnippetRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 120, message = "标题不能超过120个字符")
    private String title;

    @Size(max = 500, message = "描述不能超过500个字符")
    private String description;

    @NotBlank(message = "语言不能为空")
    @Size(max = 32, message = "语言不能超过32个字符")
    private String language;

    @NotBlank(message = "代码不能为空")
    @Size(max = 50000, message = "代码不能超过50000个字符")
    private String code;

    @Size(max = 200, message = "标签不能超过200个字符")
    private String tags;

    /** 是否公开，默认公开 */
    private Boolean isPublic = true;
}
