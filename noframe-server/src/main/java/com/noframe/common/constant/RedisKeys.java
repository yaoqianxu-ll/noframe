package com.noframe.common.constant;

/**
 * Redis Key 统一定义。
 */
public final class RedisKeys {

    private RedisKeys() {
    }

    /** 邮箱验证码 key: noframe:email:code:{scene}:{email} */
    public static String emailCode(String scene, String email) {
        return "noframe:email:code:" + scene + ":" + email;
    }

    /** 邮箱验证码发送间隔 key */
    public static String emailSendInterval(String scene, String email) {
        return "noframe:email:interval:" + scene + ":" + email;
    }

    /** 邮箱验证码错误次数 key */
    public static String emailVerifyAttempts(String scene, String email) {
        return "noframe:email:attempts:" + scene + ":" + email;
    }

    /** 邮箱验证码总发送次数（按天） key */
    public static String emailDailyLimit(String email) {
        return "noframe:email:daily:" + email;
    }

    /** 上传凭证 token */
    public static String uploadTicket(String token) {
        return "noframe:upload:ticket:" + token;
    }

    /** 文章浏览量缓冲 */
    public static String articleViewCount(Long articleId) {
        return "noframe:article:views:" + articleId;
    }

    /** 访问去重：同一 IP 同一路径 60 秒内只记录一次 */
    public static String visitDedupe(String ip, String path) {
        return "noframe:visit:dedupe:" + ip + ":" + path;
    }
}
