package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.auth.entity.SysEmailCode;
import com.noframe.auth.mapper.SysEmailCodeMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.config.NoframeProperties;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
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

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 邮箱验证码服务测试：发送、校验与错误次数限制。
 */
@ExtendWith(MockitoExtension.class)
class EmailCodeServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private SysEmailCodeMapper emailCodeMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysUserRoleMapper userRoleMapper;
    @Mock
    private EmailSender emailSender;

    private EmailCodeService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, SysEmailCode.class);
    }

    @BeforeEach
    void setUp() {
        NoframeProperties properties = new NoframeProperties();
        properties.getMail().setCodeExpireMinutes(10);
        properties.getMail().setSendIntervalSeconds(60);
        properties.getMail().setMaxVerifyAttempts(5);
        service = new EmailCodeService(redisTemplate, emailCodeMapper, userMapper,
                userRoleMapper, emailSender, properties);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void sendCodeShouldStoreHashRecordAndSendSixDigitCode() {
        when(userMapper.exists(any(Wrapper.class))).thenReturn(false);
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class))).thenReturn(true);
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(emailCodeMapper.insert(any(SysEmailCode.class))).thenReturn(1);

        service.sendCode("new@noframe.local", "REGISTER", "127.0.0.1");

        ArgumentCaptor<SysEmailCode> captor = ArgumentCaptor.forClass(SysEmailCode.class);
        verify(emailCodeMapper).insert(captor.capture());
        assertEquals("new@noframe.local", captor.getValue().getEmail());
        assertEquals(64, captor.getValue().getCodeHash().length());
        assertEquals(0, captor.getValue().getUsed());
        verify(emailSender).sendCode(eq("new@noframe.local"), anyString(), eq("REGISTER"));
    }

    @Test
    void verifyCodeShouldRejectWrongCode() {
        when(valueOperations.get(anyString())).thenReturn("123456");
        when(valueOperations.increment(anyString())).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.verifyCode("new@noframe.local", "REGISTER", "654321"));
        assertTrue(exception.getMessage().contains("验证码错误"));
    }

    @Test
    void verifyCodeShouldPassAndConsumeCode() {
        when(valueOperations.get(anyString())).thenReturn("123456");
        when(valueOperations.increment(anyString())).thenReturn(1L);
        when(emailCodeMapper.update(eq(null), any(Wrapper.class))).thenReturn(1);

        service.verifyCode("new@noframe.local", "REGISTER", "123456");

        verify(redisTemplate, org.mockito.Mockito.times(2)).delete(anyString());
    }

    @Test
    void verifyCodeShouldRejectExpiredCode() {
        when(valueOperations.get(anyString())).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.verifyCode("new@noframe.local", "REGISTER", "123456"));
        assertTrue(exception.getMessage().contains("失效"));
    }
}
