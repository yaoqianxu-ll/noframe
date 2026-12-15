package com.noframe.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章状态更新（0 草稿 / 1 发布 / 2 下线 / 3 预约发布）。
 */
@Data
@Schema(description = "文章状态")
public class ArticleStatusRequest {

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不正确")
    @Max(value = 3, message = "状态值不正确")
    private Integer status;

    /** status=3 时必填，预约发布时间 */
    private LocalDateTime scheduledPublishTime;
}
