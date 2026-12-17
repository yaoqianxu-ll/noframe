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

    /** 聊天在线用户集合 */
    public static String chatOnline() {
        return "noframe:chat:online";
    }

    /** 用户最后一次离线时间（毫秒时间戳） */
    public static String chatLastOnline(Long userId) {
        return "noframe:chat:last-online:" + userId;
    }

    /** 聊天室成员缓存 */
    public static String chatRoomMembers(Long roomId) {
        return "noframe:chat:room:members:" + roomId;
    }

    /** 聊天室未读数 */
    public static String chatUnread(Long userId, Long roomId) {
        return "noframe:chat:unread:" + userId + ":" + roomId;
    }

    /** 通知未读数 */
    public static String notificationUnread(Long userId) {
        return "noframe:notify:unread:" + userId;
    }

    /** 文章协作邀请码 */
    public static String articleInvite(String code) {
        return "noframe:article:invite:" + code;
    }

    /** 文章协作邀请码尝试频率限制 */
    public static String articleJoinRate(Long userId) {
        return "noframe:article:join:rate:" + userId;
    }

    /** 好友请求频率限制 */
    public static String friendRate(Long userId) {
        return "noframe:friend:rate:" + userId;
    }

    /** 管理端 TOTP 待确认密钥 */
    public static String adminTotpSetup(Long userId) {
        return "noframe:auth:2fa:setup:" + userId;
    }

    /** 管理端 TOTP 登录挑战 */
    public static String adminTotpLogin(String token) {
        return "noframe:auth:2fa:login:" + token;
    }

    /** 管理端 TOTP 登录挑战错误次数 */
    public static String adminTotpLoginAttempts(String token) {
        return "noframe:auth:2fa:login:attempts:" + token;
    }

    /** 第三方登录 OAuth state 防 CSRF 缓存 */
    public static String oauthState(String state) {
        return "noframe:oauth:state:" + state;
    }

    /** 第三方登录一次性交换码 */
    public static String oauthExchangeCode(String code) {
        return "noframe:oauth:code:" + code;
    }
}
