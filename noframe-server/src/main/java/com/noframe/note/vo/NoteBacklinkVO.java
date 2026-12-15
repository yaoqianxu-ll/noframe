package com.noframe.note.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 笔记反向链接。
 */
@Data
@Schema(description = "笔记反向链接")
public class NoteBacklinkVO {

    private Long sourceId;

    private String sourceSlug;

    private String sourceTitle;

    private String sourceSummary;

    private String alias;

    private String heading;

    private String context;

    private LocalDateTime publishTime;
}
