package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定时任务信息。
 */
@Data
@Schema(description = "定时任务信息")
public class ScheduledTaskVO {

    private Long id;

    @Schema(description = "任务名称")
    private String name;

    @Schema(description = "任务类型")
    private String taskType;

    @Schema(description = "每天执行时间（HH:mm）")
    private String dailyTime;

    @Schema(description = "执行计划（Cron）")
    private String cronExpression;

    @Schema(description = "备份保留天数")
    private Integer retentionDays;

    @Schema(description = "状态：1启用 0停用")
    private Integer status;

    @Schema(description = "上次执行时间")
    private LocalDateTime lastRunTime;

    @Schema(description = "上次执行结果：SUCCESS / FAILED")
    private String lastStatus;

    @Schema(description = "上次执行信息")
    private String lastMessage;

    @Schema(description = "下次执行时间")
    private LocalDateTime nextRunTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
