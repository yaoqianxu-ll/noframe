package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 创建群聊请求。
 */
@Data
@Schema(description = "创建群聊")
public class ChatRoomCreateRequest {

    @NotBlank(message = "聊天室名称不能为空")
    @Size(max = 100, message = "聊天室名称不能超过100个字符")
    private String name;

    @Size(max = 500, message = "聊天室头像地址过长")
    private String avatar;

    @NotNull(message = "请选择群成员")
    @Size(min = 2, max = 200, message = "群聊至少需要3名成员")
    private List<Long> memberIds;
}
