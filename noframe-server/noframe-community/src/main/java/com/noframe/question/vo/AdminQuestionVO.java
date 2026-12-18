package com.noframe.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台提问箱 VO。
 */
@Data
@Schema(description = "后台提问")
public class AdminQuestionVO {

    private Long id;

    private Long userId;

    private String nickname;

    private String email;

    private String content;

    private Integer status;

    private String answerContent;

    private LocalDateTime answerTime;

    private LocalDateTime createTime;
}
