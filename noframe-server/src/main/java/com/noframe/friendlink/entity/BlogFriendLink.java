package com.noframe.friendlink.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 友情链接（访客申请、站长审核与前台展示）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_friend_link")
public class BlogFriendLink extends BaseEntity {

    /** 站点名称 */
    private String name;

    /** 站点地址 */
    private String url;

    /** 头像 / Logo 地址 */
    private String avatar;

    /** 站点简介 */
    private String description;

    /** 申请人用户 ID */
    private Long applicantId;

    /** 0 待审核，1 已通过，2 已拒绝 */
    private Integer status;

    /** 排序值（升序） */
    private Integer sort;
}
