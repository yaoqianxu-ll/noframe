package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录结果")
public class LoginVO implements Serializable {

    @Schema(description = "访问令牌")
    private String token;

    @Schema(description = "令牌请求头名称")
    private String tokenName;

    private com.noframe.user.vo.UserVO user;
}
