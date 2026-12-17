package com.noframe.guestbook.mq;

import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 留言板邮件通知消费者。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GuestbookMailConsumer {

    private final GuestbookMailDispatcher dispatcher;

    @RabbitListener(queues = RabbitMqConfig.ADMIN_MAIL_QUEUE)
    public void onMessage(GuestbookMailEvent event) {
        try {
            dispatcher.dispatch(event);
        } catch (RuntimeException e) {
            log.warn("留言板邮件通知消费失败: {}", e.getMessage());
        }
    }
}
