package com.noframe.backup.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 定时任务（当前用于每日数据库备份）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_scheduled_task")
public class SysScheduledTask extends BaseEntity {

    /** 任务名称 */
    private String name;

    /** 任务类型：BACKUP 数据库备份 */
    private String taskType;

    /** 执行计划（Spring 6 位 Cron） */
    private String cronExpression;

    /** 备份保留天数 */
    private Integer retentionDays;

    /** 状态：1启用 0停用 */
    private Integer status;

    /** 上次执行时间 */
    private LocalDateTime lastRunTime;

    /** 上次执行结果：SUCCESS / FAILED */
    private String lastStatus;

    /** 上次执行信息 */
    private String lastMessage;

    /** 下次执行时间 */
    private LocalDateTime nextRunTime;
}
