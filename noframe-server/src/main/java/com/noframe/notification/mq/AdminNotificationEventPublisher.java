package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 管理端审核通知推送事件发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminNotificationEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final AdminNotificationPushDispatcher dispatcher;

    public void publish(AdminNotificationPushEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.ADMIN_NOTIFY_EXCHANGE,
                    RabbitMqConfig.ADMIN_NOTIFY_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 管理端通知投递失败，降级为本地推送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
