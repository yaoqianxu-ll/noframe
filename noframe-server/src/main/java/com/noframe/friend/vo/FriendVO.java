package com.noframe.friend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友 VO。
 */
@Data
@Schema(description = "好友")
public class FriendVO {

    private Long userId;

    private String nickname;

    private String username;

    private String avatar;

    private String bio;

    private Boolean online;

    /** 最后一次在线时间；当前在线时为 null */
    private LocalDateTime lastOnlineTime;

    private LocalDateTime createTime;
}
