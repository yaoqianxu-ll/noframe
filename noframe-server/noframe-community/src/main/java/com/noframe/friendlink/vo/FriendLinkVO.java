package com.noframe.friendlink.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 前台友链 VO。
 */
@Data
@Schema(description = "友链")
public class FriendLinkVO {

    private Long id;

    private String name;

    private String url;

    private String avatar;

    private String description;

    private Integer sort;
}
