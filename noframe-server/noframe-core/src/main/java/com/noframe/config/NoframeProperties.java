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

    private Backup backup = new Backup();

    private Alert alert = new Alert();

    private Sql sql = new Sql();

    private Ai ai = new Ai();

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

    @Data
    public static class Backup {
        /** 备份文件目录（生产环境建议挂载独立磁盘或对象存储同步目录） */
        private String dir = "./backups";
        /** 非空时通过 docker exec 在 MySQL 容器内执行 mysqldump / mysql（本地开发无客户端时使用） */
        private String dockerContainer = "";
        /** 备份保留天数，<=0 表示不自动清理 */
        private int retentionDays = 7;
        /** 定时任务扫描间隔（毫秒） */
        private long scheduleCheckMs = 30000;
        /** 还原演练专用数据库账号（需要 CREATE / DROP DATABASE 权限，留空则复用业务账号） */
        private String verifyUsername = "";
        /** 还原演练专用数据库密码 */
        private String verifyPassword = "";
        /** 是否启用每周自动还原演练 */
        private boolean verifyEnabled = true;
        /** 自动还原演练 Cron（Spring 6 位） */
        private String verifyCron = "0 0 4 * * SUN";
    }

    @Data
    public static class Alert {
        /** 是否把 Alertmanager 告警转发到飞书 / 钉钉 */
        private boolean enabled = false;
        /** FEISHU 或 DINGTALK */
        private String type = "DINGTALK";
        /** 机器人 Webhook 地址 */
        private String webhookUrl = "";
        /** 机器人加签密钥（可选） */
        private String secret = "";
        /** Alertmanager 调用内部接口时携带的令牌 */
        private String token = "";
    }

    @Data
    public static class Sql {
        /** 慢 SQL 日志阈值（毫秒） */
        private long slowThresholdMs = 500;
    }

    @Data
    public static class Ai {
        /** AI 技能包存储目录（必须在公开上传目录之外） */
        private String skillsDir = "./data/ai-skills";
        /** 单个用户或访客 IP 同时执行的 AI 会话数量 */
        private int maxConcurrentConversations = 3;
    }
}
