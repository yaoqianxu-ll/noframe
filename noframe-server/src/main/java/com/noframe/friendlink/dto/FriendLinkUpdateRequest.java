package com.noframe.friendlink.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台编辑友链请求。
 */
@Data
@Schema(description = "编辑友链")
public class FriendLinkUpdateRequest {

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

    @Schema(description = "排序值（升序）")
    private Integer sort;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 2, message = "状态值不正确")
    @Schema(description = "状态：0待审核 1已通过 2已拒绝")
    private Integer status;
}
