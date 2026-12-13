package com.noframe.common.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 基于 Redis 的接口限流。
 *
 * <p>默认按客户端 IP 计数；byUser = true 时优先按登录用户计数。</p>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 限流键后缀，留空时使用方法签名 */
    String key() default "";

    /** 窗口内允许的请求次数 */
    int limit() default 60;

    /** 窗口长度（秒） */
    int windowSeconds() default 60;

    /** 是否按登录用户计数 */
    boolean byUser() default false;

    /** 触发限流时的提示 */
    String message() default "请求过于频繁，请稍后再试";
}
