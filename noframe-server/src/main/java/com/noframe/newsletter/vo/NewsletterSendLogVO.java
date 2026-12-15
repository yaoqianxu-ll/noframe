package com.noframe.newsletter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Newsletter 发送记录 VO。
 */
@Data
@Schema(description = "Newsletter 发送记录")
public class NewsletterSendLogVO {

    private Long id;

    private String triggerType;

    private String subject;

    private Integer articleCount;

    private Integer recipientCount;

    private Integer successCount;

    private Integer failCount;

    private String status;

    private String message;

    private LocalDateTime startTime;

    private LocalDateTime finishTime;

    private LocalDateTime createTime;
}
