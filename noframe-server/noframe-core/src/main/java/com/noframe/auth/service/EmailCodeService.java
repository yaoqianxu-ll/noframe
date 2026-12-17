package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.auth.entity.SysEmailCode;
import com.noframe.auth.mapper.SysEmailCodeMapper;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.config.NoframeProperties;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;

/**
 * 邮箱验证码服务：有效期、发送频率、错误次数限制、一次性使用。
 */
@Slf4j
@Service
public class EmailCodeService {

    private static final String SCENE_REGISTER = "REGISTER";
    private static final String SCENE_LOGIN = "LOGIN";
    private static final String SCENE_RESET = "RESET";
    private static final String SCENE_CHANGE = "CHANGE";
    private static final String SCENE_USERNAME = "USERNAME";
    /** 设置 / 修改登录密码 */
    private static final String SCENE_PASSWORD = "PASSWORD";
    /** 管理端两步验证找回 */
    private static final String SCENE_TWO_FACTOR = "TWO_FACTOR";
    private static final int DAILY_LIMIT = 10;

    private final StringRedisTemplate redisTemplate;
    private final SysEmailCodeMapper emailCodeMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final EmailSender emailSender;
    private final NoframeProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmailCodeService(StringRedisTemplate redisTemplate,
                            SysEmailCodeMapper emailCodeMapper,
                            SysUserMapper userMapper,
                            SysUserRoleMapper userRoleMapper,
                            EmailSender emailSender,
                            NoframeProperties properties) {
        this.redisTemplate = redisTemplate;
        this.emailCodeMapper = emailCodeMapper;
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.emailSender = emailSender;
        this.properties = properties;
    }

    public void sendCode(String email, String scene, String ip) {
        validateScene(scene);
        boolean exists = userMapper.exists(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, email));
        if (SCENE_REGISTER.equals(scene) && exists) {
            throw new BusinessException("该邮箱已注册，请直接登录");
        }
        if (SCENE_CHANGE.equals(scene) && exists) {
            throw new BusinessException("该邮箱已被其他账号使用");
        }
        if ((SCENE_LOGIN.equals(scene) || SCENE_RESET.equals(scene)
                || SCENE_USERNAME.equals(scene) || SCENE_TWO_FACTOR.equals(scene)
                || SCENE_PASSWORD.equals(scene)) && !exists) {
            throw new BusinessException("该邮箱尚未注册");
        }

        String intervalKey = RedisKeys.emailSendInterval(scene, email);
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(intervalKey, "1", Duration.ofSeconds(properties.getMail().getSendIntervalSeconds()));
        if (Boolean.FALSE.equals(acquired)) {
            throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "验证码发送过于频繁，请稍后再试");
        }

        String dailyKey = RedisKeys.emailDailyLimit(email);
        Long dailyCount = redisTemplate.opsForValue().increment(dailyKey);
        if (dailyCount != null && dailyCount == 1) {
            redisTemplate.expire(dailyKey, Duration.ofDays(1));
        }
        if (dailyCount != null && dailyCount > DAILY_LIMIT) {
            throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "该邮箱今日验证码发送次数已达上限");
        }

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        Duration ttl = Duration.ofMinutes(properties.getMail().getCodeExpireMinutes());
        redisTemplate.opsForValue().set(RedisKeys.emailCode(scene, email), code, ttl);
        redisTemplate.delete(RedisKeys.emailVerifyAttempts(scene, email));

        SysEmailCode record = new SysEmailCode();
        record.setEmail(email);
        record.setCodeHash(sha256(code));
        record.setScene(scene);
        record.setExpiresTime(LocalDateTime.now().plus(ttl));
        record.setUsed(0);
        record.setIp(ip);
        emailCodeMapper.insert(record);

        try {
            emailSender.sendCode(email, code, scene);
        } catch (RuntimeException e) {
            redisTemplate.delete(RedisKeys.emailCode(scene, email));
            throw e;
        }
        log.info("邮箱验证码已生成并提交发送, scene={}, email={}", scene, maskEmail(email));
    }

    public void verifyCode(String email, String scene, String code) {
        validateScene(scene);
        String cacheKey = RedisKeys.emailCode(scene, email);
        String expected = redisTemplate.opsForValue().get(cacheKey);
        if (expected == null) {
            throw new BusinessException("验证码已失效，请重新获取");
        }

        String attemptsKey = RedisKeys.emailVerifyAttempts(scene, email);
        Long attempts = redisTemplate.opsForValue().increment(attemptsKey);
        if (attempts != null && attempts == 1) {
            redisTemplate.expire(attemptsKey, Duration.ofMinutes(properties.getMail().getCodeExpireMinutes()));
        }
        if (attempts != null && attempts > properties.getMail().getMaxVerifyAttempts()) {
            redisTemplate.delete(cacheKey);
            throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "验证码错误次数过多，请重新获取");
        }
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), code.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException("验证码错误");
        }

        redisTemplate.delete(cacheKey);
        redisTemplate.delete(attemptsKey);
        emailCodeMapper.update(null, new LambdaUpdateWrapper<SysEmailCode>()
                .eq(SysEmailCode::getEmail, email)
                .eq(SysEmailCode::getScene, scene)
                .eq(SysEmailCode::getCodeHash, sha256(code))
                .eq(SysEmailCode::getUsed, 0)
                .set(SysEmailCode::getUsed, 1));
    }

    private void validateScene(String scene) {
        if (!SCENE_REGISTER.equals(scene) && !SCENE_LOGIN.equals(scene)
                && !SCENE_RESET.equals(scene) && !SCENE_CHANGE.equals(scene)
                && !SCENE_USERNAME.equals(scene) && !SCENE_TWO_FACTOR.equals(scene)
                && !SCENE_PASSWORD.equals(scene)) {
            throw new BusinessException("验证码场景不正确");
        }
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("哈希计算失败", e);
        }
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(Math.max(at, 0));
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
