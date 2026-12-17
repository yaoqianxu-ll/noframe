package com.noframe.webhook.dto;

import com.noframe.webhook.enums.WebhookType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 保存 Webhook 配置请求。
 */
@Data
public class WebhookSaveRequest {

    @NotNull(message = "请选择机器人类型")
    private WebhookType type;

    @NotBlank(message = "请填写 Webhook 地址")
    @Size(max = 1000, message = "Webhook 地址过长")
    private String url;

    @Size(max = 255, message = "签名密钥过长")
    private String secret;

    private Boolean enabled;
}
