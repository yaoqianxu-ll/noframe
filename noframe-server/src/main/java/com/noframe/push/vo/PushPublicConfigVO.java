package com.noframe.push.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 前台 Web Push 公开配置。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Web Push 公开配置")
public class PushPublicConfigVO {

    private boolean enabled;

    private String publicKey;
}
