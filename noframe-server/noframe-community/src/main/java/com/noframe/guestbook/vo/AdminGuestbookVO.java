package com.noframe.guestbook.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台留言 VO。
 */
@Data
@Schema(description = "后台留言")
public class AdminGuestbookVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String email;

    private String content;

    private Integer status;

    private String replyContent;

    private LocalDateTime replyTime;

    private LocalDateTime createTime;
}
