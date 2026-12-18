package com.noframe.webmention.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.webmention.entity.BlogWebmention;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogWebmentionMapper extends BaseMapper<BlogWebmention> {
}
