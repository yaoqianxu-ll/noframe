package com.noframe.friendlink.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 友链申请请求。
 */
@Data
@Schema(description = "友链申请")
public class FriendLinkApplyRequest {

    @NotBlank(message = "站点名称不能为空")
    @Size(max = 64, message = "站点名称长度不能超过 64 个字符")
    @Schema(description = "站点名称")
    private String name;

    @NotBlank(message = "站点地址不能为空")
    @Size(max = 500, message = "站点地址长度不能超过 500 个字符")
    @Pattern(regexp = "^https?://.+", message = "站点地址需以 http:// 或 https:// 开头")
    @Schema(description = "站点地址")
    private String url;

    @Size(max = 500, message = "头像地址长度不能超过 500 个字符")
    @Schema(description = "头像 / Logo 地址")
    private String avatar;

    @Size(max = 255, message = "站点简介长度不能超过 255 个字符")
    @Schema(description = "站点简介")
    private String description;
}
