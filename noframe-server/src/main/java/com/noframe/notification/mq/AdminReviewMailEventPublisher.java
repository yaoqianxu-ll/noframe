package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 审核邮件通知发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminReviewMailEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final AdminReviewMailDispatcher dispatcher;

    public void publish(AdminReviewMailEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.ADMIN_NOTIFY_EXCHANGE,
                    RabbitMqConfig.ADMIN_MAIL_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 审核邮件通知投递失败，降级为本地发送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
