package com.noframe.webhook.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 文章推送事件发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticlePushEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ArticlePushDispatcher dispatcher;

    public void publish(ArticlePushEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.ARTICLE_EXCHANGE,
                    RabbitMqConfig.ARTICLE_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 文章推送投递失败，降级为本地推送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
