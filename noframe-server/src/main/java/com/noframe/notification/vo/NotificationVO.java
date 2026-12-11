package com.noframe.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户通知 VO。
 */
@Data
@Schema(description = "用户通知")
public class NotificationVO {

    private Long id;

    private String type;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    private String link;

    private Integer readStatus;

    private Integer actionStatus;

    private LocalDateTime createTime;

    private LocalDateTime readTime;
}
