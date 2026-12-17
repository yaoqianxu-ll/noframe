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

    @Schema(description = "是否需要在完成两步验证后才能登录")
    private Boolean require2fa;

    @Schema(description = "两步验证登录挑战令牌")
    private String challengeToken;

    @Schema(description = "挑战有效期（秒）")
    private Long challengeExpiresIn;

    private com.noframe.user.vo.UserVO user;

    public LoginVO(String token, String tokenName, com.noframe.user.vo.UserVO user) {
        this.token = token;
        this.tokenName = tokenName;
        this.user = user;
    }
}
