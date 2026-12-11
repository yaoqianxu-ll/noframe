package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 邀请好友加入聊天室。
 */
@Data
@Schema(description = "邀请入群")
public class ChatInviteRequest {

    @NotEmpty(message = "请选择要邀请的好友")
    @Size(max = 100, message = "一次最多邀请100人")
    private List<Long> userIds;
}
