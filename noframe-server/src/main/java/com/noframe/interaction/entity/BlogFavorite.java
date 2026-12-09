package com.noframe.interaction.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章收藏记录。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_favorite")
public class BlogFavorite extends BaseEntity {

    private Long userId;

    private Long articleId;
}
