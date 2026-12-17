package com.noframe.friend.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.chat.service.ChatPresenceService;
import com.noframe.common.exception.BusinessException;
import com.noframe.friend.entity.SysUserFriend;
import com.noframe.friend.mapper.SysUserFriendMapper;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 好友请求接受后必须建立双向关系。
 */
@ExtendWith(MockitoExtension.class)
class FriendServiceTest {

    @Mock
    private SysUserFriendMapper friendMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private ChatPresenceService presenceService;
    @Mock
    private StringRedisTemplate redisTemplate;

    private FriendService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, SysUserFriend.class);
    }

    @BeforeEach
    void setUp() {
        service = new FriendService(friendMapper, userMapper, presenceService, redisTemplate);
    }

    @Test
    void acceptShouldInsertReverseRelation() {
        SysUserFriend request = new SysUserFriend();
        request.setId(1L);
        request.setUserId(2L);
        request.setFriendId(3L);
        request.setStatus(0);
        when(friendMapper.selectById(1L)).thenReturn(request);
        when(friendMapper.selectOne(any())).thenReturn(null);

        service.accept(1L, 3L);

        ArgumentCaptor<SysUserFriend> captor = ArgumentCaptor.forClass(SysUserFriend.class);
        verify(friendMapper).insert(captor.capture());
        SysUserFriend reverse = captor.getValue();
        assertEquals(3L, reverse.getUserId());
        assertEquals(2L, reverse.getFriendId());
        assertEquals(1, reverse.getStatus());
    }

    @Test
    void acceptShouldRejectNonRecipient() {
        SysUserFriend request = new SysUserFriend();
        request.setId(1L);
        request.setUserId(2L);
        request.setFriendId(3L);
        request.setStatus(0);
        when(friendMapper.selectById(1L)).thenReturn(request);

        assertThrows(BusinessException.class, () -> service.accept(1L, 9L));
        verify(friendMapper, never()).insert(any(SysUserFriend.class));
    }
}
