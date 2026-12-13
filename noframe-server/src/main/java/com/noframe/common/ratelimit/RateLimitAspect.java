package com.noframe.common.ratelimit;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

/**
 * 限流切面：Redis 原子自增 + 首次设置过期时间。
 *
 * <p>Redis 不可用时放行请求，避免限流组件故障导致登录、评论等核心链路不可用。</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>(
            "local c = redis.call('INCR', KEYS[1]); "
                    + "if c == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end; "
                    + "return c",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    @Around("@annotation(rateLimit)")
    public Object around(ProceedingJoinPoint joinPoint, RateLimit rateLimit) throws Throwable {
        String key = buildKey(joinPoint, rateLimit);
        try {
            Long count = redisTemplate.execute(SCRIPT, List.of(key),
                    String.valueOf(rateLimit.windowSeconds()));
            if (count != null && count > rateLimit.limit()) {
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, rateLimit.message());
            }
        } catch (BusinessException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("限流检查失败，已放行请求: {}", e.getMessage());
        }
        return joinPoint.proceed();
    }

    private String buildKey(ProceedingJoinPoint joinPoint, RateLimit rateLimit) {
        String suffix = rateLimit.key().isBlank()
                ? joinPoint.getSignature().toShortString()
                : rateLimit.key();
        String identity;
        if (rateLimit.byUser()) {
            identity = currentUserId();
        } else {
            identity = clientIp();
        }
        return "noframe:rate:" + suffix + ":" + identity;
    }

    private String currentUserId() {
        try {
            if (StpUtil.isLogin()) {
                return "u" + StpUtil.getLoginIdAsLong();
            }
        } catch (RuntimeException ignored) {
            // 未登录或无请求上下文时回退到 IP
        }
        return clientIp();
    }

    private String clientIp() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return "unknown";
        }
        HttpServletRequest request = attributes.getRequest();
        return IpUtils.getClientIp(request);
    }
}
