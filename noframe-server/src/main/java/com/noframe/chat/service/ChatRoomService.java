package com.noframe.chat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.chat.dto.ChatRoomCreateRequest;
import com.noframe.chat.entity.ChatMessage;
import com.noframe.chat.entity.ChatRoom;
import com.noframe.chat.entity.ChatRoomMember;
import com.noframe.chat.mapper.ChatMessageMapper;
import com.noframe.chat.mapper.ChatRoomMapper;
import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.chat.vo.ChatMemberVO;
import com.noframe.chat.vo.ChatMessageVO;
import com.noframe.chat.vo.ChatRoomVO;
import com.noframe.chat.vo.WsEnvelope;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.friend.service.FriendService;
import com.noframe.notification.entity.SysNotification;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 聊天室服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatRoomService {

    private final ChatRoomMapper roomMapper;
    private final ChatRoomMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final SysUserMapper userMapper;
    private final FriendService friendService;
    private final NotificationService notificationService;
    private final ChatMessageService messageService;
    private final ChatPresenceService presenceService;
    private final ChatPushService pushService;
    private final StringRedisTemplate redisTemplate;

    public List<ChatRoomVO> listRooms(Long userId) {
        List<ChatRoom> rooms = roomMapper.selectRoomsByUser(userId);
        List<ChatRoomVO> result = new ArrayList<>(rooms.size());
        for (ChatRoom room : rooms) {
            List<ChatRoomMember> members = memberMapper.selectActiveMembers(room.getId());
            result.add(toRoomVO(room, userId, members));
        }
        return result;
    }

    public ChatRoomVO detail(Long roomId, Long userId) {
        ChatRoom room = requireRoom(roomId);
        requireMember(roomId, userId);
        return toRoomVO(room, userId, memberMapper.selectActiveMembers(roomId));
    }

    @Transactional
    public ChatRoomVO createGroup(ChatRoomCreateRequest request, Long userId) {
        List<Long> memberIds = request.getMemberIds() == null ? List.of()
                : request.getMemberIds().stream()
                .filter(Objects::nonNull)
                .filter(id -> !id.equals(userId))
                .distinct()
                .toList();
        if (memberIds.size() < 2) {
            throw new BusinessException("群聊至少需要3名成员");
        }
        for (Long memberId : memberIds) {
            SysUser user = userMapper.selectById(memberId);
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                throw new BusinessException("群成员不存在或已被禁用");
            }
            if (!friendService.areFriends(userId, memberId)) {
                throw new BusinessException("只能邀请好友加入聊天室");
            }
        }
        ChatRoom room = new ChatRoom();
        room.setName(request.getName().trim());
        room.setAvatar(request.getAvatar() == null ? "" : request.getAvatar());
        room.setType("GROUP");
        room.setOwnerId(userId);
        room.setNotice("");
        room.setMemberCount(memberIds.size() + 1);
        room.setLastMessagePreview("");
        room.setStatus(1);
        roomMapper.insert(room);
        insertMember(room.getId(), userId, "OWNER", 0L);
        for (Long memberId : memberIds) {
            insertMember(room.getId(), memberId, "MEMBER", 0L);
        }
        presenceService.evictRoomMembers(room.getId());
        ChatMessageVO systemMessage = messageService.sendSystem(room.getId(), userId, "群聊已创建");
        ChatRoomVO detail = detail(room.getId(), userId);
        afterCommit(() -> {
            pushService.pushToRoom(room.getId(), new WsEnvelope("CHAT_MESSAGE", systemMessage));
            pushService.pushToRoom(room.getId(), new WsEnvelope("ROOM_UPDATED", Map.of("roomId", room.getId())));
        });
        return detail;
    }

    @Transactional
    public ChatRoomVO createPrivate(Long userId, Long targetId) {
        if (targetId == null || Objects.equals(userId, targetId)) {
            throw new BusinessException("不能与自己创建私聊");
        }
        SysUser target = userMapper.selectById(targetId);
        if (target == null || target.getStatus() == null || target.getStatus() != 1) {
            throw new BusinessException("用户不存在或已被禁用");
        }
        if (!friendService.areFriends(userId, targetId)) {
            throw new BusinessException("只能与好友发起私聊");
        }
        ChatRoom existing = roomMapper.selectPrivateRoom(userId, targetId);
        if (existing != null) {
            return detail(existing.getId(), userId);
        }
        String privateKey = Math.min(userId, targetId) + ":" + Math.max(userId, targetId);
        existing = roomMapper.selectOne(new LambdaQueryWrapper<ChatRoom>()
                .eq(ChatRoom::getPrivateKey, privateKey)
                .eq(ChatRoom::getStatus, 1)
                .last("LIMIT 1"));
        if (existing != null) {
            return detail(existing.getId(), userId);
        }
        ChatRoom room = new ChatRoom();
        room.setPrivateKey(privateKey);
        room.setName("");
        room.setAvatar("");
        room.setType("PRIVATE");
        room.setOwnerId(null);
        room.setNotice("");
        room.setMemberCount(2);
        room.setLastMessagePreview("");
        room.setStatus(1);
        try {
            roomMapper.insert(room);
        } catch (DuplicateKeyException e) {
            ChatRoom duplicated = roomMapper.selectOne(new LambdaQueryWrapper<ChatRoom>()
                    .eq(ChatRoom::getPrivateKey, privateKey)
                    .eq(ChatRoom::getStatus, 1)
                    .last("LIMIT 1"));
            if (duplicated != null) {
                return detail(duplicated.getId(), userId);
            }
            throw e;
        }
        insertMember(room.getId(), userId, "MEMBER", 0L);
        insertMember(room.getId(), targetId, "MEMBER", 0L);
        presenceService.evictRoomMembers(room.getId());
        return detail(room.getId(), userId);
    }

    @Transactional
    public void invite(Long roomId, List<Long> userIds, Long operatorId) {
        ChatRoom room = requireRoom(roomId);
        ChatRoomMember operator = requireMember(roomId, operatorId);
        if (!"OWNER".equals(operator.getRole()) && !"ADMIN".equals(operator.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有群主或管理员可以邀请成员");
        }
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Long ownerId = room.getOwnerId();
        if (ownerId == null) {
            throw new BusinessException("私聊不能邀请成员");
        }
        SysUser inviter = userMapper.selectById(operatorId);
        String inviterName = inviter == null || !StringUtils.hasText(inviter.getNickname())
                ? "群成员" : inviter.getNickname();
        Set<Long> inviteTargets = new LinkedHashSet<>(userIds);
        for (Long targetId : inviteTargets) {
            if (targetId == null || targetId.equals(operatorId)) {
                continue;
            }
            if (memberMapper.selectActiveMember(roomId, targetId) != null) {
                continue;
            }
            if (!friendService.areFriends(operatorId, targetId) && !friendService.areFriends(ownerId, targetId)) {
                throw new BusinessException("只能邀请群主或操作者的好友加入聊天室");
            }
            notificationService.create(targetId, "CHAT_INVITE",
                    inviterName + " 邀请你加入聊天室 " + room.getName(),
                    "点击通知中的按钮加入聊天室",
                    "CHAT_ROOM", roomId,
                    "/chat?room=" + roomId + "&invite={id}");
        }
    }

    @Transactional
    public ChatRoomVO acceptInvite(Long notificationId, Long userId) {
        SysNotification notification = notificationService.getOwned(userId, notificationId);
        if (!"CHAT_INVITE".equals(notification.getType())) {
            throw new BusinessException("该通知不是聊天室邀请");
        }
        if (notification.getActionStatus() != null && notification.getActionStatus() != 0) {
            throw new BusinessException("该邀请已处理");
        }
        ChatRoom room = requireRoom(notification.getBizId());
        ChatRoomMember existing = memberMapper.selectOne(new LambdaQueryWrapper<ChatRoomMember>()
                .eq(ChatRoomMember::getRoomId, room.getId())
                .eq(ChatRoomMember::getUserId, userId)
                .last("LIMIT 1"));
        Long lastMessageId = room.getLastMessageId() == null ? 0L : room.getLastMessageId();
        if (existing != null && existing.getStatus() != null && existing.getStatus() == 1) {
            notificationService.markAction(userId, notificationId, 1);
            return detail(room.getId(), userId);
        }
        if (existing == null) {
            insertMember(room.getId(), userId, "MEMBER", lastMessageId);
        } else {
            memberMapper.update(null, new LambdaUpdateWrapper<ChatRoomMember>()
                    .eq(ChatRoomMember::getId, existing.getId())
                    .set(ChatRoomMember::getStatus, 1)
                    .set(ChatRoomMember::getRole, "MEMBER")
                    .set(ChatRoomMember::getLastReadMessageId, lastMessageId)
                    .set(ChatRoomMember::getJoinTime, LocalDateTime.now()));
        }
        long memberCount = memberMapper.countActiveMembers(room.getId());
        roomMapper.update(null, new LambdaUpdateWrapper<ChatRoom>()
                .eq(ChatRoom::getId, room.getId())
                .set(ChatRoom::getMemberCount, memberCount));
        presenceService.evictRoomMembers(room.getId());

        SysUser user = userMapper.selectById(userId);
        String nickname = user == null || !StringUtils.hasText(user.getNickname()) ? "新成员" : user.getNickname();
        notificationService.markAction(userId, notificationId, 1);
        if (room.getOwnerId() != null && !room.getOwnerId().equals(userId)) {
            notificationService.create(room.getOwnerId(), "SYSTEM", "成员加入",
                    nickname + " 接受了邀请加入聊天室 " + room.getName(),
                    "CHAT_ROOM", room.getId(), "/chat?room=" + room.getId());
        }
        ChatMessageVO systemMessage = messageService.sendSystem(room.getId(), userId, nickname + " 加入了聊天室");
        ChatRoomVO detail = detail(room.getId(), userId);
        afterCommit(() -> {
            pushService.pushToUsers(List.of(userId), new WsEnvelope("ROOM_JOINED",
                    Map.of("roomId", room.getId(), "room", detail)));
            pushService.pushToRoom(room.getId(), new WsEnvelope("CHAT_MESSAGE", systemMessage));
            pushService.pushToRoom(room.getId(), new WsEnvelope("ROOM_UPDATED", Map.of("roomId", room.getId())));
        });
        return detail;
    }

    @Transactional
    public void rejectInvite(Long notificationId, Long userId) {
        SysNotification notification = notificationService.getOwned(userId, notificationId);
        if (!"CHAT_INVITE".equals(notification.getType())) {
            throw new BusinessException("该通知不是聊天室邀请");
        }
        if (notification.getActionStatus() != null && notification.getActionStatus() != 0) {
            throw new BusinessException("该邀请已处理");
        }
        notificationService.markAction(userId, notificationId, 2);
    }

    public ChatRoomMember requireMember(Long roomId, Long userId) {
        ChatRoomMember member = memberMapper.selectActiveMember(roomId, userId);
        if (member == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该聊天室成员");
        }
        return member;
    }

    private ChatRoom requireRoom(Long roomId) {
        ChatRoom room = roomId == null ? null : roomMapper.selectById(roomId);
        if (room == null || room.getStatus() == null || room.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "聊天室不存在");
        }
        return room;
    }

    private void insertMember(Long roomId, Long userId, String role, Long lastReadMessageId) {
        ChatRoomMember member = new ChatRoomMember();
        member.setRoomId(roomId);
        member.setUserId(userId);
        member.setRole(role);
        member.setLastReadMessageId(lastReadMessageId == null ? 0L : lastReadMessageId);
        member.setJoinTime(LocalDateTime.now());
        member.setStatus(1);
        memberMapper.insert(member);
    }

    private ChatRoomVO toRoomVO(ChatRoom room, Long userId, List<ChatRoomMember> members) {
        ChatRoomVO vo = new ChatRoomVO();
        vo.setId(room.getId());
        vo.setName(room.getName());
        vo.setAvatar(room.getAvatar());
        vo.setType(room.getType());
        vo.setOwnerId(room.getOwnerId());
        vo.setNotice(room.getNotice());
        vo.setMemberCount(members.isEmpty() ? room.getMemberCount() : members.size());
        vo.setLastMessageId(room.getLastMessageId());
        vo.setLastMessagePreview(room.getLastMessagePreview());
        vo.setLastMessageTime(room.getLastMessageTime());
        vo.setCreateTime(room.getCreateTime());

        List<ChatMemberVO> memberVOs = buildMemberVOs(members);
        vo.setMembers(memberVOs);
        vo.setOnlineCount((int) memberVOs.stream().filter(m -> Boolean.TRUE.equals(m.getOnline())).count());

        ChatMemberVO self = memberVOs.stream()
                .filter(member -> member.getUserId().equals(userId))
                .findFirst().orElse(null);
        vo.setUnreadCount(unreadCount(userId, room.getId(), self));

        if ("PRIVATE".equals(room.getType())) {
            ChatMemberVO other = memberVOs.stream()
                    .filter(member -> !member.getUserId().equals(userId))
                    .findFirst().orElse(null);
            vo.setDisplayName(other == null || !StringUtils.hasText(other.getNickname())
                    ? "私聊" : other.getNickname());
            vo.setDisplayAvatar(other == null || other.getAvatar() == null ? "" : other.getAvatar());
        } else {
            vo.setDisplayName(StringUtils.hasText(room.getName()) ? room.getName() : "未命名群聊");
            vo.setDisplayAvatar(room.getAvatar() == null ? "" : room.getAvatar());
        }
        return vo;
    }

    private List<ChatMemberVO> buildMemberVOs(List<ChatRoomMember> members) {
        if (members.isEmpty()) {
            return List.of();
        }
        Set<Long> online = presenceService.onlineUserIds();
        List<Long> userIds = members.stream().map(ChatRoomMember::getUserId).toList();
        Map<Long, SysUser> users = new HashMap<>();
        userMapper.selectBatchIds(userIds).forEach(user -> users.put(user.getId(), user));
        List<ChatMemberVO> result = new ArrayList<>(members.size());
        for (ChatRoomMember member : members) {
            SysUser user = users.get(member.getUserId());
            ChatMemberVO vo = new ChatMemberVO();
            vo.setUserId(member.getUserId());
            vo.setRole(member.getRole());
            vo.setLastReadMessageId(member.getLastReadMessageId());
            vo.setJoinTime(member.getJoinTime());
            boolean isOnline = online.contains(member.getUserId());
            vo.setOnline(isOnline);
            if (!isOnline) {
                LocalDateTime lastOnline = presenceService.lastOnlineTime(member.getUserId());
                vo.setLastOnlineTime(lastOnline != null ? lastOnline
                        : (user == null ? null : user.getLastLoginTime()));
            }
            if (user != null) {
                vo.setNickname(user.getNickname());
                vo.setUsername(user.getUsername());
                vo.setAvatar(user.getAvatar());
            }
            result.add(vo);
        }
        return result;
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private long unreadCount(Long userId, Long roomId, ChatMemberVO self) {
        String key = RedisKeys.chatUnread(userId, roomId);
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return Long.parseLong(cached);
            }
        } catch (RuntimeException e) {
            log.warn("读取聊天未读数失败: {}", e.getMessage());
        }
        long lastRead = self == null || self.getLastReadMessageId() == null ? 0L : self.getLastReadMessageId();
        long count = messageMapper.countUnread(roomId, userId, lastRead);
        try {
            redisTemplate.opsForValue().set(key, String.valueOf(count));
        } catch (RuntimeException e) {
            log.warn("回填聊天未读数失败: {}", e.getMessage());
        }
        return count;
    }
}
