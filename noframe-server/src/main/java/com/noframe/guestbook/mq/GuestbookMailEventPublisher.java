package com.noframe.guestbook.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 留言板邮件通知发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuestbookMailEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final GuestbookMailDispatcher dispatcher;

    public void publish(GuestbookMailEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.ADMIN_NOTIFY_EXCHANGE,
                    RabbitMqConfig.ADMIN_MAIL_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 留言板邮件通知投递失败，降级为本地发送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
