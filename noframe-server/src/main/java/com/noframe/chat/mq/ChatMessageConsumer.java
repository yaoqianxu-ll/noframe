package com.noframe.chat.mq;

import com.noframe.chat.service.ChatMessageService;
import com.noframe.chat.service.ChatPushService;
import com.noframe.chat.vo.ChatMessageVO;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 聊天消息消费者：落库后推送给在线成员。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatMessageConsumer {

    private final ChatMessageService messageService;
    private final ChatPushService pushService;

    @RabbitListener(queues = RabbitMqConfig.CHAT_QUEUE)
    public void onMessage(ChatMessageEvent event) {
        ChatMessageVO message = messageService.send(event.getRoomId(), event.getSenderId(),
                event.getMsgType(), event.getContent(), event.getArticleId(), event.getClientMsgId(),
                event.getExtra());
        if (event.getClientMsgId() != null && !event.getClientMsgId().isBlank()) {
            pushService.pushToUsers(java.util.List.of(event.getSenderId()), new WsEnvelope("CHAT_ACK",
                    java.util.Map.of("clientMsgId", event.getClientMsgId())));
        }
        pushService.pushToRoom(event.getRoomId(), new WsEnvelope("CHAT_MESSAGE", message));
    }
}
