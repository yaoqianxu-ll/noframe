package com.noframe.article.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文章协作者 VO。
 */
@Data
@Schema(description = "文章协作者")
public class ArticleCollaboratorVO {

    private Long userId;

    private String username;

    private String nickname;

    private String avatar;

    private String role;

    private LocalDateTime createTime;
}
