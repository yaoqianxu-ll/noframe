package com.noframe.note.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.note.entity.BlogNoteLink;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlogNoteLinkMapper extends BaseMapper<BlogNoteLink> {

    @Delete("DELETE FROM blog_note_link")
    int clearAll();

    @Update("UPDATE blog_note_link SET target_note_id = NULL WHERE target_note_id = #{targetId}")
    int clearTarget(@Param("targetId") Long targetId);

    /** 合并重复笔记时把指向源笔记的反向链接转交给目标笔记。 */
    @Update("UPDATE blog_note_link SET target_note_id = #{newTargetId} WHERE target_note_id = #{oldTargetId}")
    int retarget(@Param("oldTargetId") Long oldTargetId, @Param("newTargetId") Long newTargetId);
}
