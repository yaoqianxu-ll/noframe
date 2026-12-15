package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 第三方登录交换结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "第三方登录结果")
public class OAuthExchangeVO {

    private LoginVO session;

    private String redirect;
}
