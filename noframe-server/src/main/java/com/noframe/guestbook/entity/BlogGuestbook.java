package com.noframe.guestbook.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 留言板留言（访客留言与站长回复）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_guestbook")
public class BlogGuestbook extends BaseEntity {

    private Long userId;

    private String content;

    /** 0 待审核，1 已通过，2 已拒绝 */
    private Integer status;

    /** 站长回复内容 */
    private String replyContent;

    private Long replyAdminId;

    private LocalDateTime replyTime;
}
