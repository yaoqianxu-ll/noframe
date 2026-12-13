package com.noframe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 两步验证动态码请求。
 */
@Data
public class TwoFactorCodeRequest {

    @NotBlank(message = "请输入动态码")
    @Size(max = 32, message = "动态码格式不正确")
    private String code;
}
