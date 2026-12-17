package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文章协作邀请码。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article_invite")
public class BlogArticleInvite extends BaseEntity {

    private Long articleId;

    private Long inviterId;

    private String code;

    private LocalDateTime expiresTime;

    private Integer maxUses;

    private Integer usedCount;

    /** 1 有效，0 失效 */
    private Integer status;
}
