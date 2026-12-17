package com.noframe.backup.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 备份还原演练记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_backup_drill")
public class SysBackupDrill extends BaseEntity {

    /** 被演练的备份文件名 */
    private String backupName;

    /** 结果：SUCCESS / FAILED */
    private String status;

    /** 结果说明 */
    private String message;

    /** 恢复后的表数量 */
    private Integer tableCount;

    /** 核心表行数合计 */
    private Long totalRows;

    /** 演练耗时（毫秒） */
    private Long durationMs;
}
