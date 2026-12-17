package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 用户邮件通知消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserMailConsumer {

    private final UserMailDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.USER_MAIL_QUEUE)
    public void onMessage(UserMailEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("用户邮件通知消费失败: {}", e.getMessage());
        }
    }
}
