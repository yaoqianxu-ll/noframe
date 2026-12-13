package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 备份面板概览。
 */
@Data
@Schema(description = "备份面板概览")
public class BackupOverviewVO {

    @Schema(description = "备份文件列表（按时间倒序）")
    private List<BackupVO> items;

    @Schema(description = "保留天数，<=0 表示不自动清理")
    private int retentionDays;

    @Schema(description = "服务端备份目录")
    private String directory;

    @Schema(description = "服务端备份 / 恢复命令是否可用")
    private boolean toolAvailable;
}
