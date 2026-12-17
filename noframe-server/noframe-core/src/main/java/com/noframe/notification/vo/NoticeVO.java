package com.noframe.notification.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公告 / 通知 VO。
 */
@Data
@Schema(description = "公告 / 通知")
public class NoticeVO {

    private Long id;

    private String title;

    private String content;

    private String type;

    private Integer status;

    private Long publisherId;

    private String publisherName;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
