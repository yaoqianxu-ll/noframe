package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新已读游标。
 */
@Data
@Schema(description = "更新已读")
public class ChatReadRequest {

    @NotNull(message = "消息ID不能为空")
    @Min(value = 1, message = "消息ID不正确")
    private Long messageId;
}
