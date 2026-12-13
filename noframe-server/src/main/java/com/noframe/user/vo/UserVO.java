package com.noframe.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户信息 VO。
 */
@Data
@Schema(description = "用户信息")
public class UserVO {

    private Long id;

    private String username;

    private String email;

    private String nickname;

    private String avatar;

    private String pendingAvatar;

    private Integer avatarReviewStatus;

    private String bio;

    private Integer status;

    private List<String> roles;

    private Boolean totpEnabled;

    private LocalDateTime lastLoginTime;

    private LocalDateTime createTime;
}
