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

    private String nickname;

    private String avatar;

    private String bio;

    /** 1 正常，0 禁用 */
    private Integer status;

    private LocalDateTime lastLoginTime;
}
