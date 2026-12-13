package com.noframe.auth.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.auth.service.MailConfigService.MailSettings;
import com.noframe.auth.util.TotpUtils;
import com.noframe.auth.vo.TwoFactorEnableVO;
import com.noframe.auth.vo.TwoFactorRecoverySendVO;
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
    private final EmailCodeService emailCodeService;
    private final MailConfigService mailConfigService;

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
        clearTotp(user);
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
        SysUser user = loadChallengeUser(challengeToken);
        String key = RedisKeys.adminTotpLogin(challengeToken);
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

    /**
     * 身份验证器丢失且恢复码用完时，向账号绑定邮箱发送验证码。
     * 只有通过密码校验拿到登录挑战后才能调用，避免邮箱探测。
     */
    public TwoFactorRecoverySendVO sendRecoveryCode(String challengeToken, String ip) {
        SysUser user = loadChallengeUser(challengeToken);
        MailSettings settings = mailConfigService.settings();
        if (!settings.enabled() || !settings.configured()) {
            throw new BusinessException(400,
                    "邮件服务未启用或未配置，无法通过邮箱找回；请联系服务器管理员重置两步验证");
        }
        emailCodeService.sendCode(user.getEmail(), "TWO_FACTOR", ip);
        return new TwoFactorRecoverySendVO(maskEmail(user.getEmail()));
    }

    /**
     * 校验邮箱验证码并关闭两步验证，随后由 AuthService 直接签发登录令牌。
     */
    @Transactional
    public SysUser recoverLogin(String challengeToken, String code) {
        SysUser user = loadChallengeUser(challengeToken);
        emailCodeService.verifyCode(user.getEmail(), "TWO_FACTOR", code);
        clearTotp(user);
        redisTemplate.delete(List.of(RedisKeys.adminTotpLogin(challengeToken),
                RedisKeys.adminTotpLoginAttempts(challengeToken)));
        log.warn("管理端通过邮箱验证码重置两步验证: userId={}", user.getId());
        return user;
    }

    /**
     * 已登录状态下重新生成恢复码，旧恢复码立即失效。
     */
    @Transactional
    public TwoFactorEnableVO regenerateRecoveryCodes(Long userId, String password, String code) {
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
        List<String> recoveryCodes = generateRecoveryCodes();
        updateRecoveryCodes(userId, recoveryCodes);
        log.info("管理端已重新生成恢复码: userId={}，共 {} 个", userId, recoveryCodes.size());
        return new TwoFactorEnableVO(recoveryCodes);
    }

    public boolean isEnabled(SysUser user) {
        return user != null && user.getTotpEnabled() != null && user.getTotpEnabled() == 1
                && StringUtils.hasText(user.getTotpSecret());
    }

    private SysUser loadChallengeUser(String challengeToken) {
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
        return user;
    }

    private void clearTotp(SysUser user) {
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getTotpSecret, null)
                .set(SysUser::getTotpEnabled, 0)
                .set(SysUser::getTotpRecoveryCodes, ""));
        // 同步内存对象，确保本次登录返回的 UserVO 不残留已启用状态
        user.setTotpSecret(null);
        user.setTotpEnabled(0);
        user.setTotpRecoveryCodes("");
    }

    private void updateRecoveryCodes(Long userId, List<String> recoveryCodes) {
        String hashes = recoveryCodes.stream()
                .map(this::normalizeRecoveryCode)
                .map(passwordEncoder::encode)
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getTotpRecoveryCodes, hashes));
    }

    private String maskEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return "";
        }
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(Math.max(at, 0));
        }
        return email.charAt(0) + "***" + email.substring(at);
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
