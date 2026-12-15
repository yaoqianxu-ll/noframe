package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 可用的第三方登录平台。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "第三方登录平台")
public class OAuthProviderVO {

    private String provider;

    private String name;
}
