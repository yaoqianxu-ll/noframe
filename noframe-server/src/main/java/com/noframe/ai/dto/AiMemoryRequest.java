package com.noframe.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增 / 编辑 AI 长期记忆。
 */
@Data
public class AiMemoryRequest {

    @NotBlank(message = "记忆内容不能为空")
    @Size(max = 500, message = "记忆内容不能超过500个字符")
    private String content;

    @Pattern(regexp = "PREFERENCE|AGREEMENT|FACT", message = "记忆类型不正确")
    private String category;

    private Boolean enabled;
}
