package com.noframe.snippet.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.snippet.entity.BlogSnippet;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogSnippetMapper extends BaseMapper<BlogSnippet> {
}
