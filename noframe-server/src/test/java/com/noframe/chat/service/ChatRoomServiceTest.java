package com.noframe.chat.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.chat.dto.ChatRoomCreateRequest;
import com.noframe.chat.entity.ChatRoom;
import com.noframe.chat.entity.ChatRoomMember;
import com.noframe.chat.mapper.ChatMessageMapper;
import com.noframe.chat.mapper.ChatRoomMapper;
import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.chat.vo.ChatRoomVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.friend.service.FriendService;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 群聊创建约束与成员写入测试。
 */
@ExtendWith(MockitoExtension.class)
class ChatRoomServiceTest {

    @Mock
    private ChatRoomMapper roomMapper;
    @Mock
    private ChatRoomMemberMapper memberMapper;
    @Mock
    private ChatMessageMapper messageMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private FriendService friendService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private ChatMessageService messageService;
    @Mock
    private ChatPresenceService presenceService;
    @Mock
    private ChatPushService pushService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private ChatRoomService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ChatRoom.class);
        TableInfoHelper.initTableInfo(assistant, ChatRoomMember.class);
    }

    @BeforeEach
    void setUp() {
        service = new ChatRoomService(roomMapper, memberMapper, messageMapper, userMapper, friendService,
                notificationService, messageService, presenceService, pushService, redisTemplate);
    }

    @Test
    void createGroupShouldRejectLessThanThreeMembers() {
        ChatRoomCreateRequest request = new ChatRoomCreateRequest();
        request.setName("两人群");
        request.setMemberIds(List.of(2L));

        assertThrows(BusinessException.class, () -> service.createGroup(request, 10L));
        verify(roomMapper, never()).insert(any(ChatRoom.class));
    }

    @Test
    void createGroupShouldRejectNonFriend() {
        ChatRoomCreateRequest request = new ChatRoomCreateRequest();
        request.setName("好友群");
        request.setMemberIds(List.of(2L, 3L));
        when(userMapper.selectById(2L)).thenReturn(user(2L));
        when(friendService.areFriends(10L, 2L)).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.createGroup(request, 10L));
        verify(roomMapper, never()).insert(any(ChatRoom.class));
    }

    @Test
    void createGroupShouldCreateOwnerAndMembers() {
        ChatRoomCreateRequest request = new ChatRoomCreateRequest();
        request.setName("三人好友群");
        request.setMemberIds(List.of(2L, 3L));
        when(userMapper.selectById(2L)).thenReturn(user(2L));
        when(userMapper.selectById(3L)).thenReturn(user(3L));
        when(friendService.areFriends(10L, 2L)).thenReturn(true);
        when(friendService.areFriends(10L, 3L)).thenReturn(true);

        AtomicReference<ChatRoom> roomRef = new AtomicReference<>();
        doAnswer(invocation -> {
            ChatRoom room = invocation.getArgument(0);
            room.setId(100L);
            room.setCreateTime(LocalDateTime.now());
            roomRef.set(room);
            return 1;
        }).when(roomMapper).insert(any(ChatRoom.class));
        when(roomMapper.selectById(100L)).thenAnswer(invocation -> roomRef.get());
        ChatRoomMember owner = member(100L, 10L, "OWNER");
        when(memberMapper.selectActiveMember(100L, 10L)).thenReturn(owner);
        when(memberMapper.selectActiveMembers(100L)).thenReturn(List.of(
                owner, member(100L, 2L, "MEMBER"), member(100L, 3L, "MEMBER")));
        when(presenceService.onlineUserIds()).thenReturn(Set.of(2L));
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(user(10L), user(2L), user(3L)));
        when(messageMapper.countUnread(anyLong(), anyLong(), anyLong())).thenReturn(0L);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(any())).thenReturn(null);

        ChatRoomVO result = service.createGroup(request, 10L);

        assertEquals(100L, result.getId());
        assertEquals("GROUP", result.getType());
        assertEquals(3, result.getMemberCount());
        assertEquals(1, result.getOnlineCount());
        ArgumentCaptor<ChatRoomMember> memberCaptor = ArgumentCaptor.forClass(ChatRoomMember.class);
        verify(memberMapper, org.mockito.Mockito.times(3)).insert(memberCaptor.capture());
        assertEquals("OWNER", memberCaptor.getAllValues().get(0).getRole());
        assertEquals(10L, memberCaptor.getAllValues().get(0).getUserId());
        verify(messageService).sendSystem(100L, 10L, "群聊已创建");
        verify(presenceService).evictRoomMembers(100L);
    }

    private SysUser user(Long id) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setNickname("用户" + id);
        user.setUsername("user" + id);
        user.setStatus(1);
        return user;
    }

    private ChatRoomMember member(Long roomId, Long userId, String role) {
        ChatRoomMember member = new ChatRoomMember();
        member.setRoomId(roomId);
        member.setUserId(userId);
        member.setRole(role);
        member.setLastReadMessageId(0L);
        member.setStatus(1);
        member.setJoinTime(LocalDateTime.now());
        return member;
    }
}
