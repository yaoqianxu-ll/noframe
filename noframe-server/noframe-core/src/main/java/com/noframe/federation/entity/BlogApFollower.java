package com.noframe.federation.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * ActivityPub 关注者：记录关注本站的远端（如 Mastodon）账号。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_ap_follower")
public class BlogApFollower extends BaseEntity {

    /** 关注者 actor 地址（唯一） */
    private String actorId;

    /** 关注者收件箱地址 */
    private String inboxUrl;

    /** 关注者所属实例的共享收件箱（优先投递） */
    private String sharedInboxUrl;

    /** 从 actor 地址解析出的用户名 */
    private String username;

    /** 从 actor 地址解析出的实例域名 */
    private String domain;

    /** 0 待确认，1 关注中，2 已拒绝 */
    private Integer status;

    /** 原始 Follow 活动 JSON */
    private String followActivityJson;
}
