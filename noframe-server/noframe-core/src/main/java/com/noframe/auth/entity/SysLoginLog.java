package com.noframe.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 登录日志。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_login_log")
public class SysLoginLog extends BaseEntity {

    private Long userId;

    private String email;

    private String ip;

    private String userAgent;

    private String deviceType;

    private String osName;

    private String osVersion;

    private String browserName;

    private String loginType;

    private Integer success;

    private String message;
}
