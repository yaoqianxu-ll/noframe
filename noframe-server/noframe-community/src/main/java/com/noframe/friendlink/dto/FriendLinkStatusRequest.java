package com.noframe.friendlink.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 友链审核状态请求（复用评论 / 留言审核语义：1 通过，2 拒绝）。
 */
@Data
@Schema(description = "友链审核状态")
public class FriendLinkStatusRequest {

    @NotNull(message = "状态不能为空")
    @Min(value = 1, message = "状态值不正确")
    @Max(value = 2, message = "状态值不正确")
    private Integer status;
}
