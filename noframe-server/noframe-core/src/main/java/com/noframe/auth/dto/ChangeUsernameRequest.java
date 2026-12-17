package com.noframe.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 修改登录用户名请求，需要当前邮箱验证码。
 */
@Data
@Schema(description = "修改登录用户名")
public class ChangeUsernameRequest {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_]{3,19}$",
            message = "用户名需以字母开头，长度 4-20 位，仅支持字母、数字和下划线")
    private String username;

    @NotBlank(message = "邮箱验证码不能为空")
    @Pattern(regexp = "\\d{6}", message = "验证码为6位数字")
    private String code;
}
