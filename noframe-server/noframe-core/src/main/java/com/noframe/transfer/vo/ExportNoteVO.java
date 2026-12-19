package com.noframe.transfer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 导出用笔记快照：只用于渲染 Markdown frontmatter，不直接返回给前端。
 */
@Data
@Schema(description = "导出笔记快照")
public class ExportNoteVO {

    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "URL Slug")
    private String slug;

    @Schema(description = "状态：0 草稿，1 已发布")
    private Integer status;

    @Schema(description = "分类名称，未分类为空")
    private String categoryName;

    @Schema(description = "标签名称列表")
    private List<String> tags;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private String summary;

    private String content;
}
