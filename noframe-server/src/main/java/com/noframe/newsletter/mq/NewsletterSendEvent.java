package com.noframe.newsletter.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Newsletter 周报投递消息，经 RabbitMQ 异步发送。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NewsletterSendEvent {

    private Long logId;

    private String subject;

    private List<NewsletterArticle> articles;
}
