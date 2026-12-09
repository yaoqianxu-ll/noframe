package com.noframe.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发表评论请求。
 */
@Data
@Schema(description = "发表评论")
public class CreateCommentRequest {

    @NotNull(message = "文章 ID 不能为空")
    private Long articleId;

    @NotBlank(message = "评论内容不能为空")
    @Size(min = 1, max = 2000, message = "评论内容长度需在 1 到 2000 个字符之间")
    private String content;

    @Schema(description = "回复的父评论 ID，可选")
    private Long parentId;
}
