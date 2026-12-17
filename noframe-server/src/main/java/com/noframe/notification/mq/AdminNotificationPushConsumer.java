package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 管理端审核通知推送消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminNotificationPushConsumer {

    private final AdminNotificationPushDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.ADMIN_NOTIFY_QUEUE)
    public void onMessage(AdminNotificationPushEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("管理端通知推送消费失败: {}", e.getMessage());
        }
    }
}
