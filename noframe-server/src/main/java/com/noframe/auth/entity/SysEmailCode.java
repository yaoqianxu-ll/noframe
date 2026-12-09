package com.noframe.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 邮箱验证码发送记录（仅保存哈希，不保存明文）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_email_code")
public class SysEmailCode extends BaseEntity {

    private String email;

    private String codeHash;

    private String scene;

    private LocalDateTime expiresTime;

    private Integer used;

    private String ip;
}
