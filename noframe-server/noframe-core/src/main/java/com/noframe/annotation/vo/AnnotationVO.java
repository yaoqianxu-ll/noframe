package com.noframe.annotation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 划线批注 VO。
 */
@Data
@Schema(description = "划线批注")
public class AnnotationVO {

    private Long id;

    private Long articleId;

    private String quote;

    private Integer startOffset;

    private Integer endOffset;

    private String note;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
