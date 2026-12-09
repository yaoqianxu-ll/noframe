package com.noframe.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志 VO。
 */
@Data
@Schema(description = "登录日志")
public class LoginLogVO {

    private Long id;

    private String email;

    private String ip;

    private String userAgent;

    private String loginType;

    private Integer success;

    private String message;

    private LocalDateTime createTime;
}
