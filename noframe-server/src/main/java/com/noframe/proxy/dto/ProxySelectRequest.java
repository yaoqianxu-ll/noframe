package com.noframe.proxy.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 切换代理出口节点请求。
 */
@Data
@Schema(description = "切换代理节点")
public class ProxySelectRequest {

    @NotBlank(message = "节点名称不能为空")
    @Size(max = 160, message = "节点名称过长")
    private String name;
}
