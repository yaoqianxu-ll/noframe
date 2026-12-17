package com.noframe.chat.netty;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.chat.session.ChatSessionRegistry;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于 Netty Channel 的会话注册表。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NettyChatSessionRegistry implements ChatSessionRegistry {

    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<Long, Set<Channel>> userChannels = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> channelUsers = new ConcurrentHashMap<>();

    public void bind(Long userId, Channel channel) {
        userChannels.computeIfAbsent(userId, key -> ConcurrentHashMap.newKeySet()).add(channel);
        channelUsers.put(channel.id().asLongText(), userId);
    }

    public Long userId(Channel channel) {
        return channelUsers.get(channel.id().asLongText());
    }

    public Long unbind(Channel channel) {
        Long userId = channelUsers.remove(channel.id().asLongText());
        if (userId == null) {
            return null;
        }
        Set<Channel> channels = userChannels.get(userId);
        if (channels != null) {
            channels.remove(channel);
            if (channels.isEmpty()) {
                userChannels.remove(userId, channels);
            }
        }
        return userId;
    }

    @Override
    public boolean isOnline(Long userId) {
        Set<Channel> channels = userChannels.get(userId);
        return channels != null && !channels.isEmpty();
    }

    @Override
    public void sendToUser(Long userId, Object envelope) {
        if (userId == null) {
            return;
        }
        Set<Channel> channels = userChannels.get(userId);
        if (channels == null || channels.isEmpty()) {
            return;
        }
        String payload;
        try {
            payload = objectMapper.writeValueAsString(envelope);
        } catch (Exception e) {
            log.warn("WebSocket 消息序列化失败: {}", e.getMessage());
            return;
        }
        for (Channel channel : channels) {
            if (channel.isActive()) {
                channel.writeAndFlush(new TextWebSocketFrame(payload));
            }
        }
    }

    @Override
    public void sendToUsers(Collection<Long> userIds, Object envelope) {
        if (userIds == null) {
            return;
        }
        for (Long userId : userIds) {
            sendToUser(userId, envelope);
        }
    }

    public Set<Long> onlineUserIds() {
        return userChannels.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .map(java.util.Map.Entry::getKey)
                .collect(java.util.stream.Collectors.toSet());
    }
}
