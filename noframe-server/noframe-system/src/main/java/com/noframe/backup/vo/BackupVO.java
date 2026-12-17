package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 备份文件信息。
 */
@Data
@Schema(description = "备份文件信息")
public class BackupVO {

    @Schema(description = "文件名")
    private String name;

    @Schema(description = "文件大小（字节）")
    private long size;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "来源：manual 面板手动 / snapshot 恢复前快照 / auto 定时脚本")
    private String type;
}
