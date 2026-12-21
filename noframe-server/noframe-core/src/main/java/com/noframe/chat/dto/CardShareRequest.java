package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 分享个人名片到聊天室 / 私聊。
 */
@Data
@Schema(description = "分享个人名片")
public class CardShareRequest {

    @NotNull(message = "名片用户ID不能为空")
    private Long cardUserId;

    private Long roomId;

    private Long userId;
}
