package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 数据库恢复结果。
 */
@Data
@Schema(description = "数据库恢复结果")
public class RestoreResultVO {

    @Schema(description = "恢复前自动生成的快照文件名")
    private String snapshot;
}
