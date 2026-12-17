package com.noframe.article.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章协作邀请码 VO。
 */
@Data
@Schema(description = "文章协作邀请码")
public class ArticleInviteVO {

    private String code;

    private LocalDateTime expiresTime;

    private Integer maxUses;

    private Integer usedCount;
}
