package com.noframe.question.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台提问箱 VO（仅公开问答）。
 */
@Data
@Schema(description = "提问箱问答")
public class QuestionVO {

    private Long id;

    private String nickname;

    private String avatar;

    private String content;

    private String answerContent;

    private LocalDateTime answerTime;

    private LocalDateTime createTime;
}
