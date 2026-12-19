package com.noframe.inspiration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 灵感编辑请求。
 */
@Data
@Schema(description = "灵感编辑请求")
public class InspirationUpdateRequest {

    @Size(max = 2000, message = "灵感内容不能超过2000个字符")
    @Schema(description = "文本内容（图片 / 链接型灵感可为空）")
    private String content;

    @NotBlank(message = "灵感类型不能为空")
    @Pattern(regexp = "TEXT|LINK|IMAGE", message = "灵感类型仅支持 TEXT、LINK 或 IMAGE")
    @Schema(description = "类型：TEXT / LINK / IMAGE")
    private String type;

    @Size(max = 1000, message = "链接不能超过1000个字符")
    @Schema(description = "链接（可空）")
    private String url;

    @Size(max = 1000, message = "图片地址不能超过1000个字符")
    @Schema(description = "图片地址（可空）")
    private String imageUrl;

    @Min(value = 0, message = "状态取值为 0、1 或 2")
    @Max(value = 2, message = "状态取值为 0、1 或 2")
    @Schema(description = "状态：0 收件箱 / 1 已整理 / 2 已归档（可空表示不修改）")
    private Integer status;
}
