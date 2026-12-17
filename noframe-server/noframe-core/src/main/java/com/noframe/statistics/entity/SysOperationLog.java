package com.noframe.statistics.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 运维操作日志。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_operation_log")
public class SysOperationLog extends BaseEntity {

    private Long userId;

    private String username;

    private String operation;

    private String method;

    private String path;

    private String ip;

    private String params;
}
