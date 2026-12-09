package com.noframe.note.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 笔记-标签关联。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_note_tag")
public class BlogNoteTag extends BaseEntity {

    private Long noteId;

    private Long tagId;
}
