package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 打开私聊。
 */
@Data
@Schema(description = "私聊")
public class ChatPrivateRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;
}
