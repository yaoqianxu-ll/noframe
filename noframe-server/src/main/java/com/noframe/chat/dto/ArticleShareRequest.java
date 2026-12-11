package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 分享文章到聊天室 / 私聊。
 */
@Data
@Schema(description = "分享文章")
public class ArticleShareRequest {

    @NotNull(message = "文章ID不能为空")
    private Long articleId;

    private Long roomId;

    private Long userId;
}
