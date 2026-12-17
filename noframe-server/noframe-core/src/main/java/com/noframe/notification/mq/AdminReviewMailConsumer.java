package com.noframe.notification.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 审核邮件通知消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminReviewMailConsumer {

    private final AdminReviewMailDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.ADMIN_MAIL_QUEUE)
    public void onMessage(AdminReviewMailEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("审核邮件通知消费失败: {}", e.getMessage());
        }
    }
}
