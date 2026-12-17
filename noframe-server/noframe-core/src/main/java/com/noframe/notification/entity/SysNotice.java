package com.noframe.notification.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 管理端公告 / 通知。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notice")
public class SysNotice extends BaseEntity {

    private String title;

    private String content;

    /** NOTICE / ANNOUNCEMENT / ACTIVITY */
    private String type;

    /** 0 草稿，1 已发布，2 已撤回 */
    private Integer status;

    private Long publisherId;

    private LocalDateTime publishTime;
}
