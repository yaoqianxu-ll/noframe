package com.noframe.friend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 好友请求 VO。
 */
@Data
@Schema(description = "好友请求")
public class FriendRequestVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String username;

    private String avatar;

    /** IN 收到 / OUT 发出 */
    private String direction;

    private Integer status;

    private LocalDateTime createTime;
}
