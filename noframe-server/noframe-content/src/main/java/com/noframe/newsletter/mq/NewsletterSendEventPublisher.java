package com.noframe.newsletter.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Newsletter 投递事件发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewsletterSendEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final NewsletterSendDispatcher dispatcher;

    public void publish(NewsletterSendEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.NEWSLETTER_EXCHANGE,
                    RabbitMqConfig.NEWSLETTER_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ Newsletter 投递失败，降级为本地发送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
