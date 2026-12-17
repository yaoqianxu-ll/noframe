package com.noframe.friendlink.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台友链 VO。
 */
@Data
@Schema(description = "后台友链")
public class AdminFriendLinkVO {

    private Long id;

    private String name;

    private String url;

    private String avatar;

    private String description;

    private Long applicantId;

    private String applicantNickname;

    private Integer status;

    private Integer sort;

    private LocalDateTime createTime;
}
