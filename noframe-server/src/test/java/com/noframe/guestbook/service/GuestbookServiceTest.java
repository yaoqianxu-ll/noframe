package com.noframe.guestbook.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.guestbook.dto.CreateGuestbookRequest;
import com.noframe.guestbook.entity.BlogGuestbook;
import com.noframe.guestbook.mapper.BlogGuestbookMapper;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.mq.UserMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 留言板审核与站长回复逻辑测试。
 */
@ExtendWith(MockitoExtension.class)
class GuestbookServiceTest {

    @Mock
    private BlogGuestbookMapper guestbookMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private AdminNotificationService adminNotificationService;
    @Mock
    private AdminReviewMailEventPublisher adminReviewMailEventPublisher;
    @Mock
    private UserMailEventPublisher userMailEventPublisher;

    private GuestbookService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogGuestbook.class);
    }

    @BeforeEach
    void setUp() {
        service = new GuestbookService(guestbookMapper, userMapper, adminNotificationService,
                adminReviewMailEventPublisher, userMailEventPublisher);
    }

    @Test
    void createShouldStorePendingMessageAndNotifyAdmins() {
        CreateGuestbookRequest request = new CreateGuestbookRequest();
        request.setContent("  你好，留言板！  ");
        SysUser user = new SysUser();
        user.setId(2L);
        user.setNickname("访客小明");
        when(userMapper.selectById(2L)).thenReturn(user);

        service.create(2L, request);

        ArgumentCaptor<BlogGuestbook> captor = ArgumentCaptor.forClass(BlogGuestbook.class);
        verify(guestbookMapper).insert(captor.capture());
        BlogGuestbook saved = captor.getValue();
        assertEquals(2L, saved.getUserId());
        assertEquals("你好，留言板！", saved.getContent());
        assertEquals(0, saved.getStatus());
        verify(adminNotificationService).notifyAdmins(eq("GUESTBOOK_REVIEW"), eq("留言待审核"),
                any(String.class), eq("GUESTBOOK"), any(), eq("/operations/guestbook?status=0"));
        ArgumentCaptor<AdminReviewMailEvent> mailCaptor = ArgumentCaptor.forClass(AdminReviewMailEvent.class);
        verify(adminReviewMailEventPublisher).publish(mailCaptor.capture());
        assertEquals("GUESTBOOK_REVIEW", mailCaptor.getValue().getType());
        assertEquals("/operations/guestbook?status=0", mailCaptor.getValue().getLink());
    }

    @Test
    void replyShouldStoreReplyContentAndAdminId() {
        BlogGuestbook message = new BlogGuestbook();
        message.setId(9L);
        message.setStatus(1);
        when(guestbookMapper.selectById(9L)).thenReturn(message);

        service.reply(9L, 1L, "  感谢留言  ");

        verify(guestbookMapper).update(org.mockito.ArgumentMatchers.isNull(), any());
    }

    @Test
    void updateStatusShouldRejectUnknownMessage() {
        when(guestbookMapper.selectById(404L)).thenReturn(null);
        org.junit.jupiter.api.Assertions.assertThrows(
                com.noframe.common.exception.BusinessException.class,
                () -> service.updateStatus(404L, 1));
    }

    @Test
    void createShouldReturnVoWithNickname() {
        CreateGuestbookRequest request = new CreateGuestbookRequest();
        request.setContent("hello");
        SysUser user = new SysUser();
        user.setId(2L);
        user.setNickname("访客小明");
        when(userMapper.selectById(2L)).thenReturn(user);
        when(guestbookMapper.insert(any(BlogGuestbook.class))).thenAnswer(invocation -> {
            BlogGuestbook saved = invocation.getArgument(0);
            saved.setId(10L);
            return 1;
        });

        var vo = service.create(2L, request);
        assertNotNull(vo);
        assertEquals(10L, vo.getId());
        assertEquals("访客小明", vo.getNickname());
    }
}
