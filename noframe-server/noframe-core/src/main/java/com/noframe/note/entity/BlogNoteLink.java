package com.noframe.note.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 笔记双向链接（[[目标]] / [[目标|别名]] / [[目标#小节]]）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_note_link")
public class BlogNoteLink extends BaseEntity {

    private Long sourceNoteId;

    /** 目标笔记 ID，未解析时为 null */
    private Long targetNoteId;

    private String rawTarget;

    private String heading;

    private String alias;

    private String context;
}
