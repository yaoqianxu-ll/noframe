package com.noframe.friend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 好友请求：按用户名或邮箱添加。
 */
@Data
@Schema(description = "好友请求")
public class FriendRequestCreate {

    @NotBlank(message = "用户名或邮箱不能为空")
    @Size(max = 128, message = "关键词过长")
    private String keyword;
}
