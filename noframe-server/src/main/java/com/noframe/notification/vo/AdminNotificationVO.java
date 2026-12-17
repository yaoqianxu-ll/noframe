package com.noframe.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理端审核通知 VO。
 */
@Data
@Schema(description = "管理端审核通知")
public class AdminNotificationVO {

    private Long id;

    private String type;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    private String link;

    private Integer readStatus;

    private LocalDateTime readTime;

    private LocalDateTime createTime;
}
