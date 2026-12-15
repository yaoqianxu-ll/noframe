package com.noframe.newsletter.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Newsletter 发送记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("newsletter_send_log")
public class NewsletterSendLog extends BaseEntity {

    /** SCHEDULED / MANUAL */
    private String triggerType;

    private String subject;

    private Integer articleCount;

    private Integer recipientCount;

    private Integer successCount;

    private Integer failCount;

    /** PENDING / RUNNING / SUCCESS / PARTIAL / FAILED / SKIPPED */
    private String status;

    private String message;

    private LocalDateTime startTime;

    private LocalDateTime finishTime;
}
