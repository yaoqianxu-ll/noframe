package com.noframe.backup.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 可导出的数据集。
 */
@Data
@Schema(description = "可导出的数据集")
public class ExportDatasetVO {

    @Schema(description = "数据集标识，用于导出接口路径")
    private String key;

    @Schema(description = "数据集名称")
    private String label;

    @Schema(description = "说明")
    private String description;
}
