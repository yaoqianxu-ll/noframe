package com.noframe.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待审核头像 VO。
 */
@Data
@Schema(description = "头像审核记录")
public class AvatarReviewVO {

    private Long userId;

    private String nickname;

    private String email;

    private String avatar;

    private String pendingAvatar;

    private LocalDateTime avatarSubmitTime;
}
