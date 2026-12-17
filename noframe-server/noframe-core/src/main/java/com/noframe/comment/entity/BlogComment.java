package com.noframe.comment.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章评论。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_comment")
public class BlogComment extends BaseEntity {

    private Long articleId;

    private Long userId;

    private Long parentId;

    private Long rootId;

    private String content;

    /** 0 待审核，1 已通过，2 已拒绝 */
    private Integer status;
}
