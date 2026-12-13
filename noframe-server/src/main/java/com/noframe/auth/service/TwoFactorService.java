package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.auth.util.TotpUtils;
import com.noframe.auth.vo.TwoFactorEnableVO;
import com.noframe.auth.vo.TwoFactorSetupVO;
import com.noframe.auth.vo.TwoFactorStatusVO;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 管理端 TOTP 两步验证。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TwoFactorService {

    private static final String ISSUER = "NOFRAME";
    private static final Duration SETUP_TTL = Duration.ofMinutes(10);
    private static final Duration CHALLENGE_TTL = Duration.ofMinutes(5);
    private static final int MAX_CHALLENGE_ATTEMPTS = 5;
    private static final int RECOVERY_CODE_COUNT = 8;
    private static final char[] RECOVERY_ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;

    public TwoFactorStatusVO status(Long userId) {
        SysUser user = requireUser(userId);
        return new TwoFactorStatusVO(isEnabled(user), recoveryCodesRemaining(user));
    }

    /**
     * 生成待确认密钥，用户扫码并输入动态码后才真正启用。
     */
    public TwoFactorSetupVO setup(Long userId) {
        SysUser user = requireUser(userId);
        if (isEnabled(user)) {
            throw new BusinessException(ResultCode.CONFLICT, "两步验证已启用");
        }
        String secret = TotpUtils.generateSecret();
        String account = StringUtils.hasText(user.getUsername()) ? user.getUsername() : user.getEmail();
        redisTemplate.opsForValue().set(RedisKeys.adminTotpSetup(userId), secret, SETUP_TTL);
        return new TwoFactorSetupVO(secret, TotpUtils.otpauthUri(ISSUER, account, secret), ISSUER, account);
    }

    @Transactional
    public TwoFactorEnableVO enable(Long userId, String code) {
        SysUser user = requireUser(userId);
        if (isEnabled(user)) {
            throw new BusinessException(ResultCode.CONFLICT, "两步验证已启用");
        }
        String secret = redisTemplate.opsForValue().get(RedisKeys.adminTotpSetup(userId));
        if (!StringUtils.hasText(secret)) {
            throw new BusinessException(400, "密钥已过期，请重新获取");
        }
        if (!TotpUtils.verify(secret, code)) {
            throw new BusinessException(400, "动态码不正确");
        }
        List<String> recoveryCodes = generateRecoveryCodes();
        String hashes = recoveryCodes.stream()
                .map(this::normalizeRecoveryCode)
                .map(passwordEncoder::encode)
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getTotpSecret, secret)
                .set(SysUser::getTotpEnabled, 1)
                .set(SysUser::getTotpRecoveryCodes, hashes));
        redisTemplate.delete(RedisKeys.adminTotpSetup(userId));
        log.info("管理端已启用两步验证: userId={}", userId);
        return new TwoFactorEnableVO(recoveryCodes);
    }

    @Transactional
    public void disable(Long userId, String password, String code) {
        SysUser user = requireUser(userId);
        if (!isEnabled(user)) {
            throw new BusinessException(400, "两步验证尚未启用");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "密码不正确");
        }
        if (!verifySecondFactor(user, code)) {
            throw new BusinessException(400, "动态码或恢复码不正确");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getTotpSecret, null)
                .set(SysUser::getTotpEnabled, 0)
                .set(SysUser::getTotpRecoveryCodes, ""));
        log.info("管理端已关闭两步验证: userId={}", userId);
    }

    /**
     * 密码校验通过后签发一次性登录挑战。
     */
    public String createLoginChallenge(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redisTemplate.opsForValue().set(RedisKeys.adminTotpLogin(token), String.valueOf(userId), CHALLENGE_TTL);
        return token;
    }

    /**
     * 校验登录挑战与动态码 / 恢复码，成功返回用户。
     */
    @Transactional
    public SysUser verifyLoginChallenge(String challengeToken, String code) {
        String key = RedisKeys.adminTotpLogin(challengeToken);
        String userIdValue = redisTemplate.opsForValue().get(key);
        if (!StringUtils.hasText(userIdValue)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录挑战已过期，请重新登录");
        }
        Long userId;
        try {
            userId = Long.valueOf(userIdValue);
        } catch (NumberFormatException e) {
            redisTemplate.delete(key);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "登录挑战无效，请重新登录");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null || !isEnabled(user)) {
            redisTemplate.delete(key);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号状态异常，请重新登录");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            redisTemplate.delete(key);
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }
        if (!verifySecondFactor(user, code)) {
            String attemptsKey = RedisKeys.adminTotpLoginAttempts(challengeToken);
            Long attempts = redisTemplate.opsForValue().increment(attemptsKey);
            if (attempts != null && attempts == 1) {
                redisTemplate.expire(attemptsKey, CHALLENGE_TTL);
            }
            if (attempts != null && attempts >= MAX_CHALLENGE_ATTEMPTS) {
                redisTemplate.delete(List.of(key, attemptsKey));
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "尝试次数过多，请重新登录");
            }
            throw new BusinessException(ResultCode.UNAUTHORIZED, "动态码或恢复码不正确");
        }
        redisTemplate.delete(List.of(key, RedisKeys.adminTotpLoginAttempts(challengeToken)));
        return user;
    }

    public boolean isEnabled(SysUser user) {
        return user != null && user.getTotpEnabled() != null && user.getTotpEnabled() == 1
                && StringUtils.hasText(user.getTotpSecret());
    }

    public int recoveryCodesRemaining(SysUser user) {
        if (user == null || !StringUtils.hasText(user.getTotpRecoveryCodes())) {
            return 0;
        }
        return (int) Arrays.stream(user.getTotpRecoveryCodes().split("\n"))
                .filter(StringUtils::hasText)
                .count();
    }

    private boolean verifySecondFactor(SysUser user, String code) {
        if (StringUtils.hasText(user.getTotpSecret()) && TotpUtils.verify(user.getTotpSecret(), code)) {
            return true;
        }
        return consumeRecoveryCode(user, code);
    }

    /**
     * 恢复码每码只能用一次，命中后立即从用户记录中移除。
     */
    private boolean consumeRecoveryCode(SysUser user, String code) {
        if (!StringUtils.hasText(user.getTotpRecoveryCodes()) || !StringUtils.hasText(code)) {
            return false;
        }
        String normalized = normalizeRecoveryCode(code);
        if (normalized.isEmpty()) {
            return false;
        }
        List<String> hashes = new ArrayList<>(Arrays.asList(user.getTotpRecoveryCodes().split("\n")));
        for (int i = 0; i < hashes.size(); i++) {
            String hash = hashes.get(i);
            if (!StringUtils.hasText(hash)) {
                continue;
            }
            if (passwordEncoder.matches(normalized, hash)) {
                hashes.remove(i);
                String remaining = String.join("\n", hashes);
                userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                        .eq(SysUser::getId, user.getId())
                        .set(SysUser::getTotpRecoveryCodes, remaining));
                user.setTotpRecoveryCodes(remaining);
                log.info("管理端使用恢复码登录: userId={}，剩余 {} 个", user.getId(), hashes.size());
                return true;
            }
        }
        return false;
    }

    private List<String> generateRecoveryCodes() {
        List<String> codes = new ArrayList<>(RECOVERY_CODE_COUNT);
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            StringBuilder builder = new StringBuilder(10);
            for (int j = 0; j < 10; j++) {
                builder.append(RECOVERY_ALPHABET[RANDOM.nextInt(RECOVERY_ALPHABET.length)]);
            }
            codes.add(builder.substring(0, 5) + "-" + builder.substring(5));
        }
        return codes;
    }

    private String normalizeRecoveryCode(String code) {
        return code == null ? "" : code.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }
}
