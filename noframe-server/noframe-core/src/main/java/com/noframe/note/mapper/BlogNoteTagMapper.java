package com.noframe.note.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.note.entity.BlogNoteTag;
import com.noframe.tag.entity.BlogTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BlogNoteTagMapper extends BaseMapper<BlogNoteTag> {

    @Select("""
            SELECT t.* FROM blog_tag t
            INNER JOIN blog_note_tag nt ON t.id = nt.tag_id
            WHERE nt.note_id = #{noteId}
            ORDER BY t.id
            """)
    List<BlogTag> selectTagsByNoteId(@Param("noteId") Long noteId);
}
