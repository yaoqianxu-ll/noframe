package com.noframe.federation.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台 ActivityPub 关注者视图。
 */
@Data
public class AdminFollowerVO {

    private Long id;

    private String actorId;

    private String username;

    private String domain;

    private String inboxUrl;

    private String sharedInboxUrl;

    /** 0 待确认，1 关注中，2 已拒绝 */
    private Integer status;

    private LocalDateTime createTime;
}
