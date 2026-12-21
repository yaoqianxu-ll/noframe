package com.noframe.chat.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * REST 发送消息请求。
 */
@Data
@Schema(description = "发送消息")
public class ChatMessageRequest {

    @NotBlank(message = "消息类型不能为空")
    @Pattern(regexp = "TEXT|IMAGE|ARTICLE|PROFILE_CARD|VOICE|VIDEO|LOCATION", message = "消息类型不正确")
    private String msgType;

    @Size(max = 2000, message = "消息内容不能超过2000个字符")
    private String content;

    private Long articleId;

    @Size(max = 64, message = "客户端消息ID过长")
    private String clientMsgId;

    @Size(max = 1000, message = "扩展数据不能超过1000个字符")
    private String extra;
}
