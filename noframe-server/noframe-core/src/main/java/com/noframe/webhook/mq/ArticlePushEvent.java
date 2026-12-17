package com.noframe.webhook.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文章发布推送消息，经 RabbitMQ 投递给 Webhook 消费者。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArticlePushEvent {

    private Long articleId;

    private String title;

    private String slug;

    private String summary;

    private String publishTime;
}
