package com.noframe.presence.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 在线心跳上报请求。
 */
@Data
@Schema(description = "在线心跳上报")
public class PresenceHeartbeatRequest {

    @NotBlank(message = "访客标识不能为空")
    @Size(max = 64, message = "访客标识过长")
    @Schema(description = "访客标识（前端 localStorage 持久化）")
    private String visitorId;

    @Size(max = 200, message = "访问路径过长")
    @Schema(description = "当前页面路径（route.fullPath）")
    private String path = "";

    @Size(max = 120, message = "标题过长")
    @Schema(description = "当前页面标题（文章标题等），可选")
    private String title;
}
