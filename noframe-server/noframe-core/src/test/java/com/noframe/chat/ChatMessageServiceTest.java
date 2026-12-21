package com.noframe.chat.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.chat.entity.ChatRoom;
import com.noframe.chat.entity.ChatRoomMember;
import com.noframe.chat.mapper.ChatMessageMapper;
import com.noframe.chat.mapper.ChatRoomMapper;
import com.noframe.chat.mapper.ChatRoomMemberMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * 聊天富媒体消息校验测试。
 */
@ExtendWith(MockitoExtension.class)
class ChatMessageServiceTest {

    private static final long ROOM_ID = 1L;
    private static final long USER_ID = 2L;

    @Mock
    private ChatMessageMapper messageMapper;
    @Mock
    private ChatRoomMapper roomMapper;
    @Mock
    private ChatRoomMemberMapper memberMapper;
    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogArticleCollaboratorMapper collaboratorMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ChatPresenceService presenceService;
    @Mock
    private NotificationService notificationService;

    private ChatMessageService service;

    @BeforeEach
    void setUp() {
        service = new ChatMessageService(messageMapper, roomMapper, memberMapper, articleMapper,
                collaboratorMapper, userMapper, redisTemplate, presenceService, notificationService,
                new ObjectMapper());
        ChatRoom room = new ChatRoom();
        room.setId(ROOM_ID);
        room.setStatus(1);
        when(roomMapper.selectById(ROOM_ID)).thenReturn(room);
        ChatRoomMember member = new ChatRoomMember();
        member.setRoomId(ROOM_ID);
        member.setUserId(USER_ID);
        when(memberMapper.selectActiveMember(ROOM_ID, USER_ID)).thenReturn(member);
    }

    @Test
    void voiceWithMetadataPasses() {
        assertDoesNotThrow(() -> service.validateSend(ROOM_ID, USER_ID, "VOICE",
                "https://cdn.example.com/voice.webm", null,
                "{\"duration\":12,\"size\":34567}"));
    }

    @Test
    void voiceDurationOutOfRangeRejected() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "VOICE",
                "https://cdn.example.com/voice.webm", null, "{\"duration\":301}"));
    }

    @Test
    void videoCoverMustBeSafeUrl() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "VIDEO",
                "https://cdn.example.com/video.mp4", null,
                "{\"duration\":20,\"cover\":\"javascript:alert(1)\"}"));
    }

    @Test
    void locationAcceptsValidCoordinates() {
        assertDoesNotThrow(() -> service.validateSend(ROOM_ID, USER_ID, "LOCATION", "天安门",
                null, "{\"lat\":39.9087,\"lng\":116.3975,\"name\":\"天安门\",\"address\":\"北京市东城区\"}"));
    }

    @Test
    void locationRejectsOutOfRangeCoordinates() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "LOCATION",
                "位置", null, "{\"lat\":100,\"lng\":116.3975}"));
    }

    @Test
    void locationRequiresExtra() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "LOCATION",
                "位置", null, null));
    }

    @Test
    void unknownMessageTypeRejected() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "FILE",
                "https://cdn.example.com/a.pdf", null, null));
    }

    @Test
    void profileCardWithValidExtraPasses() {
        SysUser cardUser = new SysUser();
        cardUser.setId(9L);
        cardUser.setStatus(1);
        when(userMapper.selectById(9L)).thenReturn(cardUser);
        assertDoesNotThrow(() -> service.validateSend(ROOM_ID, USER_ID, "PROFILE_CARD",
                "小明", null, "{\"userId\":9}"));
    }

    @Test
    void profileCardWithoutExtraRejected() {
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "PROFILE_CARD",
                "小明", null, null));
    }

    @Test
    void profileCardWithMissingUserRejected() {
        when(userMapper.selectById(99L)).thenReturn(null);
        assertThrows(BusinessException.class, () -> service.validateSend(ROOM_ID, USER_ID, "PROFILE_CARD",
                "小明", null, "{\"userId\":99}"));
    }
}
