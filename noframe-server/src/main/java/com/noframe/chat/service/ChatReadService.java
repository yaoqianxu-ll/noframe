package com.noframe.chat.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.chat.entity.ChatMessage;
import com.noframe.chat.entity.ChatRoomMember;
import com.noframe.chat.mapper.ChatMessageMapper;
import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.chat.vo.ChatReadEventVO;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 已读游标服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatReadService {

    private final ChatRoomMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final SysUserMapper userMapper;
    private final ChatPushService pushService;
    private final StringRedisTemplate redisTemplate;

    @Transactional
    public Long markRead(Long roomId, Long messageId, Long userId) {
        ChatRoomMember member = memberMapper.selectActiveMember(roomId, userId);
        if (member == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该聊天室成员");
        }
        ChatMessage message = messageMapper.selectById(messageId);
        if (message == null || !message.getRoomId().equals(roomId)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "消息不存在");
        }
        long current = member.getLastReadMessageId() == null ? 0L : member.getLastReadMessageId();
        long next = Math.max(current, messageId);
        if (next > current) {
            memberMapper.update(null, new LambdaUpdateWrapper<ChatRoomMember>()
                    .eq(ChatRoomMember::getId, member.getId())
                    .set(ChatRoomMember::getLastReadMessageId, next));
            try {
                redisTemplate.delete(RedisKeys.chatUnread(userId, roomId));
            } catch (RuntimeException e) {
                log.warn("清理聊天未读数失败: {}", e.getMessage());
            }
        }
        return next;
    }

    public void broadcast(Long roomId, Long userId, Long lastReadMessageId) {
        SysUser user = userMapper.selectById(userId);
        String nickname = user == null || !StringUtils.hasText(user.getNickname()) ? "" : user.getNickname();
        pushService.pushToRoom(roomId, new WsEnvelope("CHAT_READ",
                new ChatReadEventVO(roomId, userId, nickname, lastReadMessageId)));
    }
}
