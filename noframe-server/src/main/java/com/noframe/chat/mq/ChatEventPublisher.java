package com.noframe.chat.mq;

import com.noframe.chat.service.ChatMessageService;
import com.noframe.chat.service.ChatPushService;
import com.noframe.chat.vo.ChatMessageVO;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * 聊天消息事件发布器，Rabbit 不可用时同步降级落库并推送。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ChatMessageService messageService;
    private final ChatPushService pushService;

    public void publish(ChatMessageEvent event) {
        try {
            CorrelationData correlation = new CorrelationData();
            correlation.getFuture().whenComplete((confirm, error) -> {
                if (error != null || confirm == null || !confirm.isAck() || correlation.getReturned() != null) {
                    log.warn("RabbitMQ 未确认聊天消息，降级本地处理: error={}",
                            error == null ? "nack/returned" : error.getMessage());
                    java.util.concurrent.CompletableFuture.runAsync(() -> fallback(event));
                }
            });
            rabbitTemplate.convertAndSend(RabbitMqConfig.CHAT_EXCHANGE, RabbitMqConfig.CHAT_ROUTING_KEY,
                    event, correlation);
        } catch (RuntimeException e) {
            log.warn("RabbitMQ 聊天消息投递失败，降级为本地处理: {}", e.getMessage());
            fallback(event);
        }
    }

    private void fallback(ChatMessageEvent event) {
        try {
            ChatMessageVO message = messageService.send(event.getRoomId(), event.getSenderId(),
                    event.getMsgType(), event.getContent(), event.getArticleId(), event.getClientMsgId(),
                    event.getExtra());
            if (event.getClientMsgId() != null && !event.getClientMsgId().isBlank()) {
                pushService.pushToUsers(java.util.List.of(event.getSenderId()), new WsEnvelope("CHAT_ACK",
                        java.util.Map.of("clientMsgId", event.getClientMsgId())));
            }
            pushService.pushToRoom(event.getRoomId(), new WsEnvelope("CHAT_MESSAGE", message));
        } catch (RuntimeException e) {
            log.warn("聊天消息本地降级失败: roomId={}, error={}", event.getRoomId(), e.getMessage());
        }
    }
}
