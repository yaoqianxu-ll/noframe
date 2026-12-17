package com.noframe.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公开用户主页信息（不包含邮箱、角色等敏感字段）。
 */
@Data
@Schema(description = "公开用户主页")
public class UserProfileVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatar;

    private String bio;

    /** 是否当前在线（WebSocket 连接） */
    private Boolean online;

    /** 最后在线时间：优先取 WebSocket 离线时间，其次取最后登录时间 */
    private LocalDateTime lastOnlineTime;

    /** 注册时间 */
    private LocalDateTime createTime;

    /** 已发布文章数 */
    private Long articleCount;

    /** IP 属地（省份简称），无法识别时为空 */
    private String location;
}
