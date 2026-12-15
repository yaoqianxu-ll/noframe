package com.noframe.newsletter.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 前台 Newsletter 状态。
 */
@Data
@Schema(description = "Newsletter 订阅状态")
public class NewsletterStatusVO {

    private boolean enabled;

    private boolean subscribed;

    private String email;
}
