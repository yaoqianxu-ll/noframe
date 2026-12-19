package com.noframe.transfer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 内容导入结果。
 *
 * <p>{@code total = imported + skipped + failed}，{@code skippedAttachments} 为被替换为
 * 文字提示的附件引用数量（不上传图片）。</p>
 */
@Data
@Schema(description = "内容导入结果")
public class ImportResultVO {

    @Schema(description = "解析到的 Markdown 文件总数", example = "12")
    private int total;

    @Schema(description = "成功创建为草稿的数量", example = "10")
    private int imported;

    @Schema(description = "跳过的文件数量（隐藏目录、路径越级、超过大小或数量限制、正文为空等）", example = "1")
    private int skipped;

    @Schema(description = "创建失败的文件数量", example = "1")
    private int failed;

    @Schema(description = "被替换为文字提示的附件引用数量", example = "3")
    private int skippedAttachments;

    @Schema(description = "明细说明，最多 50 条")
    private List<String> messages = new ArrayList<>();
}
