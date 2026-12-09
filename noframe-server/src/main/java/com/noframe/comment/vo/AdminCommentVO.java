package com.noframe.comment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台评论 VO。
 */
@Data
@Schema(description = "后台评论")
public class AdminCommentVO {

    private Long id;

    private Long articleId;

    private String articleTitle;

    private Long userId;

    private String nickname;

    private String email;

    private String content;

    private Long parentId;

    private Long rootId;

    private Integer status;

    private LocalDateTime createTime;
}
