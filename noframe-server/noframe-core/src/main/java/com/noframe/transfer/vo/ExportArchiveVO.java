package com.noframe.transfer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 导出压缩包：供 Controller 组装下载响应。
 */
@Data
@Schema(description = "导出压缩包")
public class ExportArchiveVO {

    @Schema(description = "下载文件名", example = "noframe-export-20260102-0930.zip")
    private String fileName;

    @Schema(description = "ZIP 二进制内容", hidden = true)
    private byte[] content;
}
