package com.noframe.note.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.note.entity.BlogNote;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogNoteMapper extends BaseMapper<BlogNote> {
}
