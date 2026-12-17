package com.noframe.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 文章审核请求。
 */
@Data
@Schema(description = "文章审核")
public class ArticleReviewRequest {

    @NotNull(message = "审核结果不能为空")
    private Boolean pass;

    @Size(max = 500, message = "审核意见不能超过500个字符")
    private String remark;
}
