package com.noframe.inspiration.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 灵感创建请求。
 */
@Data
@Schema(description = "灵感创建请求")
public class InspirationCreateRequest {

    @NotBlank(message = "灵感内容不能为空")
    @Size(max = 2000, message = "灵感内容不能超过2000个字符")
    @Schema(description = "文本内容")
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

    @Pattern(regexp = "WEB|SHARE", message = "来源仅支持 WEB 或 SHARE")
    @Schema(description = "来源：WEB（默认）或 SHARE（PWA 分享）")
    private String source;
}
