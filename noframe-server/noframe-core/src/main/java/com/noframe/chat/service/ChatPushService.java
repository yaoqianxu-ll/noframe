package com.noframe.chat.service;

import com.noframe.chat.session.ChatSessionRegistry;
import com.noframe.chat.vo.WsEnvelope;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Collection;

/**
 * WebSocket 推送服务；Netty 未启用时静默跳过。
 */
@Service
@RequiredArgsConstructor
public class ChatPushService {

    private final ObjectProvider<ChatSessionRegistry> registryProvider;
    private final ChatPresenceService presenceService;

    public void pushToUsers(Collection<Long> userIds, Object envelope) {
        ChatSessionRegistry registry = registryProvider.getIfAvailable();
        if (registry == null || userIds == null || userIds.isEmpty()) {
            return;
        }
        registry.sendToUsers(userIds, envelope);
    }

    public void pushToRoom(Long roomId, Object envelope) {
        pushToUsers(presenceService.roomMemberIds(roomId), envelope);
    }

    public boolean isOnline(Long userId) {
        ChatSessionRegistry registry = registryProvider.getIfAvailable();
        return registry != null && registry.isOnline(userId);
    }

    public void pushToUser(Long userId, String type, Object data) {
        pushToUsers(java.util.List.of(userId), new WsEnvelope(type, data));
    }
}
