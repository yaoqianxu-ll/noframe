package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 备份还原演练结果。
 */
@Data
@Schema(description = "备份还原演练结果")
public class BackupDrillVO {

    private Long id;

    @Schema(description = "被演练的备份文件名")
    private String backupName;

    @Schema(description = "结果：SUCCESS / FAILED")
    private String status;

    @Schema(description = "结果说明")
    private String message;

    @Schema(description = "恢复后的表数量")
    private Integer tableCount;

    @Schema(description = "核心表行数合计")
    private Long totalRows;

    @Schema(description = "演练耗时（毫秒）")
    private Long durationMs;

    @Schema(description = "演练时间")
    private LocalDateTime createTime;
}
