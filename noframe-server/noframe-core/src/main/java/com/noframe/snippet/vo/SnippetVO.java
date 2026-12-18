package com.noframe.snippet.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 代码片段 VO。
 */
@Data
@Schema(description = "代码片段")
public class SnippetVO {

    private Long id;

    private String title;

    private String description;

    private String language;

    /** 标签（逗号分隔） */
    private String tags;

    private String code;

    private Boolean isPublic;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
