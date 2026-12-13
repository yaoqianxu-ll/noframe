package com.noframe.backup.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 定时备份任务请求。
 */
@Data
@Schema(description = "定时备份任务")
public class ScheduledTaskRequest {

    @NotBlank(message = "任务名称不能为空")
    @Size(max = 64, message = "任务名称过长")
    @Schema(description = "任务名称", example = "每日数据库备份")
    private String name;

    @NotBlank(message = "执行时间不能为空")
    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "执行时间格式应为 HH:mm")
    @Schema(description = "每天执行时间（HH:mm）", example = "03:00")
    private String dailyTime;

    @NotNull(message = "保留天数不能为空")
    @Min(value = 1, message = "保留天数至少 1 天")
    @Max(value = 365, message = "保留天数最多 365 天")
    @Schema(description = "备份保留天数", example = "7")
    private Integer retentionDays;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    @Schema(description = "状态：1启用 0停用", example = "1")
    private Integer status;
}
