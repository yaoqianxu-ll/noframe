package com.noframe.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * NOFRAME 自定义配置。
 */
@Data
@ConfigurationProperties(prefix = "noframe")
public class NoframeProperties {

    /** 前台站点地址 */
    private String siteUrl = "http://localhost:5173";

    /** 管理后台地址 */
    private String adminUrl = "http://localhost:5174";

    private Mail mail = new Mail();

    private Oss oss = new Oss();

    private Storage storage = new Storage();

    private Chat chat = new Chat();

    @Data
    public static class Mail {
        private boolean enabled = false;
        private String host = "";
        private int port = 465;
        private String username = "";
        private String password = "";
        private String from = "no-reply@noframe.local";
        private boolean ssl = true;
        private int codeExpireMinutes = 10;
        private int sendIntervalSeconds = 60;
        private int maxVerifyAttempts = 5;
    }

    @Data
    public static class Oss {
        /** 默认启用 OSS；未配置完整时自动回退本地存储 */
        private boolean enabled = true;
        private String endpoint;
        private String accessKeyId;
        private String accessKeySecret;
        private String bucket;
        private String publicBaseUrl;
        private int uploadPolicyExpireSeconds = 300;
        private long maxFileSize = 104857600L;
    }

    @Data
    public static class Storage {
        private String localDir = "./uploads";
        private String localBaseUrl = "http://localhost:8080/uploads";
    }

    @Data
    public static class Chat {
        private boolean enabled = true;
        private int port = 8090;
        private String path = "/ws/chat";
        private int heartbeatSeconds = 90;
    }
}
