package com.noframe.notification.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.common.exception.BusinessException;
import com.noframe.notification.entity.SysNotification;
import com.noframe.notification.mapper.SysNotificationMapper;
import com.noframe.notification.mq.NotificationEventPublisher;
import com.noframe.notification.mq.NotificationPushEvent;
import com.noframe.notification.vo.NotificationVO;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通知写入、未读数与归属校验测试。
 */
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private SysNotificationMapper notificationMapper;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private NotificationEventPublisher eventPublisher;

    private NotificationService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, SysNotification.class);
    }

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationMapper, redisTemplate, eventPublisher);
    }

    @Test
    void createShouldInsertInitializeUnreadAndPublishEvent() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.hasKey("noframe:notify:unread:5")).thenReturn(false);
        when(notificationMapper.selectCount(any())).thenReturn(1L);
        when(notificationMapper.insert(any(SysNotification.class))).thenAnswer(invocation -> {
            SysNotification notification = invocation.getArgument(0);
            notification.setId(11L);
            notification.setCreateTime(LocalDateTime.now());
            return 1;
        });

        NotificationVO vo = service.create(5L, "SYSTEM", "标题", "内容", "ARTICLE", 1L, "/notifications");

        assertEquals(11L, vo.getId());
        assertEquals(0, vo.getReadStatus());
        verify(valueOperations).set("noframe:notify:unread:5", "1");
        ArgumentCaptor<NotificationPushEvent> eventCaptor = ArgumentCaptor.forClass(NotificationPushEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertEquals(1, eventCaptor.getValue().getUserIds().size());
        assertEquals(5L, eventCaptor.getValue().getUserIds().get(0));
        assertEquals(11L, eventCaptor.getValue().getNotifications().get(0).getId());
    }

    @Test
    void createShouldResolveNotificationIdPlaceholder() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.hasKey("noframe:notify:unread:5")).thenReturn(false);
        when(notificationMapper.selectCount(any())).thenReturn(1L);
        when(notificationMapper.insert(any(SysNotification.class))).thenAnswer(invocation -> {
            SysNotification notification = invocation.getArgument(0);
            notification.setId(12L);
            notification.setCreateTime(LocalDateTime.now());
            return 1;
        });

        NotificationVO vo = service.create(5L, "CHAT_INVITE", "邀请", "内容",
                "CHAT_ROOM", 3L, "/chat?room=3&invite={id}");

        assertEquals("/chat?room=3&invite=12", vo.getLink());
        verify(notificationMapper).update(eq(null), any());
    }

    @Test
    void markReadShouldRejectOtherUsersNotification() {
        SysNotification notification = new SysNotification();
        notification.setId(20L);
        notification.setUserId(6L);
        notification.setReadStatus(0);
        when(notificationMapper.selectById(20L)).thenReturn(notification);

        assertThrows(BusinessException.class, () -> service.markRead(5L, 20L));
        verify(notificationMapper, never()).update(eq(null), any());
    }

    @Test
    void markReadShouldDecrementCachedUnread() {
        SysNotification notification = new SysNotification();
        notification.setId(21L);
        notification.setUserId(5L);
        notification.setReadStatus(0);
        when(notificationMapper.selectById(21L)).thenReturn(notification);
        when(redisTemplate.hasKey("noframe:notify:unread:5")).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.decrement("noframe:notify:unread:5")).thenReturn(0L);

        service.markRead(5L, 21L);

        verify(notificationMapper).update(eq(null), any());
        verify(valueOperations).decrement("noframe:notify:unread:5");
    }
}
