package com.noframe.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作日志 VO。
 */
@Data
@Schema(description = "操作日志")
public class OperationLogVO {

    private Long id;

    private Long userId;

    private String username;

    private String operation;

    private String method;

    private String path;

    private String ip;

    private String params;

    private LocalDateTime createTime;
}
