package com.noframe.transfer.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 导出用文章快照：只用于渲染 Markdown frontmatter，不直接返回给前端。
 */
@Data
@Schema(description = "导出文章快照")
public class ExportArticleVO {

    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "副标题，为空时 frontmatter 不输出")
    private String subtitle;

    @Schema(description = "URL Slug")
    private String slug;

    @Schema(description = "状态：0 草稿，1 已发布，2 已下线，3 预约发布")
    private Integer status;

    @Schema(description = "审核状态：0 未提交，1 待审核，2 已通过，3 已拒绝")
    private Integer reviewStatus;

    @Schema(description = "分类名称，未分类为空")
    private String categoryName;

    @Schema(description = "标签名称列表")
    private List<String> tags;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @Schema(description = "封面地址，为空时 frontmatter 不输出")
    private String cover;

    private String summary;

    private String content;
}
