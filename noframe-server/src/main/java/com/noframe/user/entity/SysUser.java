package com.noframe.user.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /** 管理端登录用户名（普通用户为空） */
    private String username;

    private String email;

    private String password;

    /** 是否已设置可用登录密码：1 是，0 否（第三方登录自动创建） */
    private Integer passwordSet;

    private String nickname;

    private String avatar;

    /** 待审核头像地址 */
    private String pendingAvatar;

    /** 头像审核状态：0 无，1 待审核，2 已拒绝 */
    private Integer avatarReviewStatus;

    private java.time.LocalDateTime avatarSubmitTime;

    private String bio;

    /** 1 正常，0 禁用 */
    private Integer status;

    private LocalDateTime lastLoginTime;

    /** 管理端 TOTP 密钥（Base32） */
    private String totpSecret;

    /** 是否启用两步验证：1 启用，0 关闭 */
    private Integer totpEnabled;

    /** 一次性恢复码的 BCrypt 哈希，换行分隔 */
    private String totpRecoveryCodes;
}
