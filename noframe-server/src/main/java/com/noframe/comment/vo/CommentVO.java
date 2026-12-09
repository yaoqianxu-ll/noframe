package com.noframe.comment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 前台评论 VO（树形）。
 */
@Data
@Schema(description = "评论")
public class CommentVO {

    private Long id;

    private Long articleId;

    private Long userId;

    private String nickname;

    private String avatar;

    private String content;

    private Long parentId;

    private Long rootId;

    private LocalDateTime createTime;

    private List<CommentVO> replies = new ArrayList<>();
}
