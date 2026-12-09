package com.noframe.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 文章互动状态。
 */
@Data
@Schema(description = "文章互动状态")
public class InteractionVO {

    private boolean liked;

    private boolean favorited;

    private Long likeCount;

    private Long favoriteCount;

    private Long commentCount;
}
