package com.noframe.push.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 取消 Web Push 浏览器订阅。
 */
@Data
@Schema(description = "Web Push 取消订阅请求")
public class PushUnsubscribeRequest {

    @NotBlank(message = "Push 端点不能为空")
    @Size(max = 1024, message = "Push 端点过长")
    private String endpoint;
}
