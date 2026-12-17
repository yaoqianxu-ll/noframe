package com.noframe.newsletter.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Newsletter 异步发送消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewsletterSendConsumer {

    private final NewsletterSendDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.NEWSLETTER_QUEUE)
    public void onMessage(NewsletterSendEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("Newsletter 发送消费失败: {}", e.getMessage());
        }
    }
}
