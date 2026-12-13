package com.noframe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 关闭两步验证请求：需要同时校验密码与动态码。
 */
@Data
public class TwoFactorDisableRequest {

    @NotBlank(message = "请输入当前密码")
    private String password;

    @NotBlank(message = "请输入动态码")
    @Size(max = 32, message = "动态码格式不正确")
    private String code;
}
