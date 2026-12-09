package com.noframe.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 头像审核请求。
 */
@Data
@Schema(description = "头像审核")
public class AvatarReviewRequest {

    @NotNull(message = "审核结果不能为空")
    @Min(value = 1, message = "审核结果不正确")
    @Max(value = 2, message = "审核结果不正确")
    private Integer status;
}
