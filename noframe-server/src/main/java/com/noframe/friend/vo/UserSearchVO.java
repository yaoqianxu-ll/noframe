package com.noframe.friend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 用户搜索 VO。
 */
@Data
@Schema(description = "用户搜索结果")
public class UserSearchVO {

    private Long userId;

    private String nickname;

    private String username;

    private String avatar;

    /** NONE / PENDING_OUT / PENDING_IN / FRIEND / SELF */
    private String relationStatus;
}
