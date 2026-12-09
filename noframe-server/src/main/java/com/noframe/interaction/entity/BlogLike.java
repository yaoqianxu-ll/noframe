package com.noframe.interaction.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章点赞记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_like")
public class BlogLike extends BaseEntity {

    private Long userId;

    private Long articleId;
}
