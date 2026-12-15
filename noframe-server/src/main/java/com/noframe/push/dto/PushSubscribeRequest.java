package com.noframe.push.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 保存 Web Push 浏览器订阅。
 */
@Data
@Schema(description = "Web Push 订阅请求")
public class PushSubscribeRequest {

    @NotBlank(message = "Push 端点不能为空")
    @Size(max = 1024, message = "Push 端点过长")
    private String endpoint;

    @NotNull(message = "订阅密钥不能为空")
    @Valid
    private Keys keys;

    @Data
    @Schema(description = "浏览器生成的订阅密钥")
    public static class Keys {

        @NotBlank(message = "p256dh 不能为空")
        @Size(max = 255, message = "p256dh 过长")
        private String p256dh;

        @NotBlank(message = "auth 不能为空")
        @Size(max = 255, message = "auth 过长")
        private String auth;
    }
}
