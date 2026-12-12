package com.noframe.chat.service;

import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.common.constant.RedisKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 在线状态与房间成员缓存。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatPresenceService {

    private static final Duration ROOM_MEMBER_TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;
    private final ChatRoomMemberMapper memberMapper;

    /**
     * 当前 WebSocket 会话为单实例内存注册表：进程重启后清空在线集合，避免残留“幽灵在线”。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void clearStaleOnline() {
        try {
            redisTemplate.delete(RedisKeys.chatOnline());
        } catch (RuntimeException e) {
            log.warn("清理在线状态失败: {}", e.getMessage());
        }
    }

    public void online(Long userId) {
        try {
            redisTemplate.opsForSet().add(RedisKeys.chatOnline(), String.valueOf(userId));
        } catch (RuntimeException e) {
            log.warn("写入在线状态失败: {}", e.getMessage());
        }
    }

    public void offline(Long userId) {
        try {
            redisTemplate.opsForSet().remove(RedisKeys.chatOnline(), String.valueOf(userId));
            redisTemplate.opsForValue().set(RedisKeys.chatLastOnline(userId),
                    String.valueOf(System.currentTimeMillis()), Duration.ofDays(90));
        } catch (RuntimeException e) {
            log.warn("移除在线状态失败: {}", e.getMessage());
        }
    }

    /**
     * 用户最后一次离线时间；从未建立过 WebSocket 连接时返回 null。
     */
    public LocalDateTime lastOnlineTime(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            String value = redisTemplate.opsForValue().get(RedisKeys.chatLastOnline(userId));
            if (value == null || value.isBlank()) {
                return null;
            }
            return LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(Long.parseLong(value)),
                    java.time.ZoneId.systemDefault());
        } catch (RuntimeException e) {
            log.warn("读取最后在线时间失败: {}", e.getMessage());
            return null;
        }
    }

    public boolean isOnline(Long userId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.opsForSet()
                    .isMember(RedisKeys.chatOnline(), String.valueOf(userId)));
        } catch (RuntimeException e) {
            log.warn("读取在线状态失败: {}", e.getMessage());
            return false;
        }
    }

    public Set<Long> onlineUserIds() {
        try {
            Set<String> members = redisTemplate.opsForSet().members(RedisKeys.chatOnline());
            if (members == null || members.isEmpty()) {
                return Set.of();
            }
            Set<Long> ids = new HashSet<>(members.size());
            for (String member : members) {
                try {
                    ids.add(Long.valueOf(member));
                } catch (NumberFormatException ignored) {
                    // 忽略异常数据
                }
            }
            return ids;
        } catch (RuntimeException e) {
            log.warn("读取在线用户集合失败: {}", e.getMessage());
            return Set.of();
        }
    }

    public Set<Long> roomMemberIds(Long roomId) {
        String key = RedisKeys.chatRoomMembers(roomId);
        try {
            Set<String> cached = redisTemplate.opsForSet().members(key);
            if (cached != null && !cached.isEmpty()) {
                Set<Long> ids = new HashSet<>(cached.size());
                for (String value : cached) {
                    try {
                        ids.add(Long.valueOf(value));
                    } catch (NumberFormatException ignored) {
                        // 忽略异常数据
                    }
                }
                if (!ids.isEmpty()) {
                    return ids;
                }
            }
        } catch (RuntimeException e) {
            log.warn("读取房间成员缓存失败: {}", e.getMessage());
        }
        List<Long> ids = memberMapper.selectActiveUserIds(roomId);
        Set<Long> result = new HashSet<>(ids);
        try {
            if (!ids.isEmpty()) {
                redisTemplate.opsForSet().add(key, ids.stream().map(String::valueOf).toArray(String[]::new));
                redisTemplate.expire(key, ROOM_MEMBER_TTL);
            }
        } catch (RuntimeException e) {
            log.warn("写入房间成员缓存失败: {}", e.getMessage());
        }
        return result;
    }

    public void evictRoomMembers(Long roomId) {
        try {
            redisTemplate.delete(RedisKeys.chatRoomMembers(roomId));
        } catch (RuntimeException e) {
            log.warn("清理房间成员缓存失败: {}", e.getMessage());
        }
    }
}
