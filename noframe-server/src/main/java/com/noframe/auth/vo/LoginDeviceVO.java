package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录设备 VO。
 */
@Data
@Schema(description = "登录设备")
public class LoginDeviceVO {

    private Long id;

    private String deviceType;

    private String osName;

    private String osVersion;

    private String browserName;

    private String ip;

    private String loginType;

    private LocalDateTime loginTime;

    private LocalDateTime logoutTime;

    @Schema(description = "剩余有效期（秒），已离线或已过期时为 -1")
    private Long expiresInSeconds;

    private Boolean current;

    private Boolean online;
}
