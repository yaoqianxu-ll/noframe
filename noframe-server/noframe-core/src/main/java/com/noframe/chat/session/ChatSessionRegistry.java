package com.noframe.chat.session;

import java.util.Collection;

/**
 * WebSocket 会话注册表，由 Netty 实现；无实现时推送静默跳过。
 */
public interface ChatSessionRegistry {

    boolean isOnline(Long userId);

    void sendToUser(Long userId, Object envelope);

    void sendToUsers(Collection<Long> userIds, Object envelope);
}
