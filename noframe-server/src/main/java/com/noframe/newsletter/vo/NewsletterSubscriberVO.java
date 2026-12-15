package com.noframe.newsletter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台 Newsletter 订阅者 VO。
 */
@Data
@Schema(description = "Newsletter 订阅者")
public class NewsletterSubscriberVO {

    private Long id;

    private Long userId;

    private String email;

    private Integer status;

    private LocalDateTime subscribeTime;

    private LocalDateTime unsubscribeTime;

    private LocalDateTime createTime;
}
