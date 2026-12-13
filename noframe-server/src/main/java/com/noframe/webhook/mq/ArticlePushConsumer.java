package com.noframe.webhook.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 文章发布推送消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArticlePushConsumer {

    private final ArticlePushDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.ARTICLE_QUEUE)
    public void onMessage(ArticlePushEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("文章推送消费失败: {}", e.getMessage());
        }
    }
}
