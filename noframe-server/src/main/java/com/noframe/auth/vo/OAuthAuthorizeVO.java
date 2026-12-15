package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 第三方登录授权地址。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "第三方登录授权地址")
public class OAuthAuthorizeVO {

    private String provider;

    private String authorizeUrl;
}
