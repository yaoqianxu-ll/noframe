package com.noframe.note.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.note.entity.BlogNote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlogNoteMapper extends BaseMapper<BlogNote> {

    @Update("UPDATE blog_note SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
