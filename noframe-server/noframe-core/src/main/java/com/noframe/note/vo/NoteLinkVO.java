package com.noframe.note.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 笔记链接（出链 / 渲染映射）。
 */
@Data
@Schema(description = "笔记链接")
public class NoteLinkVO {

    private String rawTarget;

    private String heading;

    private String alias;

    private String context;

    private Long targetId;

    private String targetSlug;

    private String targetTitle;

    /** 目标笔记是否存在 */
    private Boolean resolved;

    /** 目标笔记是否可公开访问（已发布） */
    private Boolean accessible;
}
