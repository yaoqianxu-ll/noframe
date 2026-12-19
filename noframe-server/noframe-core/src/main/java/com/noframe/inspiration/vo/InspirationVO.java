package com.noframe.inspiration.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 灵感 VO。
 */
@Data
@Schema(description = "灵感")
public class InspirationVO {

    private Long id;

    @Schema(description = "类型：TEXT / LINK / IMAGE")
    private String type;

    @Schema(description = "文本内容")
    private String content;

    @Schema(description = "链接")
    private String url;

    @Schema(description = "图片地址")
    private String imageUrl;

    @Schema(description = "来源：WEB / SHARE / TELEGRAM")
    private String source;

    @Schema(description = "状态：0 收件箱 / 1 已整理 / 2 已归档")
    private Integer status;

    @Schema(description = "AI 生成的写作提纲")
    private String outline;

    @Schema(description = "AI 拟定的文章标题")
    private String outlineTitle;

    @Schema(description = "转为文章后的文章 ID")
    private Long articleId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
