package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 用户邮件通知发布器，Rabbit 不可用时同步降级。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserMailEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final UserMailDispatcher dispatcher;

    public void publish(UserMailEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.ADMIN_NOTIFY_EXCHANGE,
                    RabbitMqConfig.USER_MAIL_ROUTING_KEY, event);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 用户邮件通知投递失败，降级为本地发送: {}", e.getMessage());
            dispatcher.dispatch(event);
        }
    }
}
