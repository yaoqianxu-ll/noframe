package com.noframe.guestbook.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台留言 VO。
 */
@Data
@Schema(description = "留言板留言")
public class GuestbookVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String avatar;

    private String content;

    private String replyContent;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;
}
