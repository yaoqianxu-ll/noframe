package com.noframe.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 第三方登录绑定。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user_oauth")
public class SysUserOAuth extends BaseEntity {

    private Long userId;

    /** GITHUB / GITEE */
    private String provider;

    private String openId;

    private String loginName;

    private String nickname;

    private String avatar;

    private String email;

    private LocalDateTime lastLoginTime;
}
