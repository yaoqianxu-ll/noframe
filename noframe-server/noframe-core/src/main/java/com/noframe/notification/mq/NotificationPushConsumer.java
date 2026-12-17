package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 通知推送消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationPushConsumer {

    private final NotificationPushDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.NOTIFY_QUEUE)
    public void onMessage(NotificationPushEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("通知推送消费失败: {}", e.getMessage());
        }
    }
}
