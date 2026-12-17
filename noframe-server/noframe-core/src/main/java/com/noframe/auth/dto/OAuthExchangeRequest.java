package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 第三方登录一次性交换码请求。
 */
@Data
@Schema(description = "第三方登录交换码")
public class OAuthExchangeRequest {

    @NotBlank(message = "交换码不能为空")
    @Size(max = 64, message = "交换码过长")
    private String code;
}
