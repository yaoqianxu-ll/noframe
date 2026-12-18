package com.noframe.question.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 匿名提问箱：访客提问与站长回答。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_question")
public class BlogQuestion extends BaseEntity {

    /** 提问用户 ID（匿名可空） */
    private Long userId;

    /** 提问昵称 */
    private String nickname;

    /** 提问内容 */
    private String content;

    /** 0 待回答，1 已通过 / 公开，2 已拒绝 */
    private Integer status;

    /** 站长回答内容 */
    private String answerContent;

    private Long answerAdminId;

    private LocalDateTime answerTime;
}
