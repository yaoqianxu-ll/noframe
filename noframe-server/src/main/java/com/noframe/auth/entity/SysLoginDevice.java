package com.noframe.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 登录设备 / 会话记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_login_device")
public class SysLoginDevice extends BaseEntity {

    private Long userId;

    private String tokenHash;

    private String loginType;

    private String ip;

    private String userAgent;

    private String deviceType;

    private String osName;

    private String osVersion;

    private String browserName;

    private LocalDateTime loginTime;

    private LocalDateTime expiresTime;

    private Integer status;

    private LocalDateTime logoutTime;
}
