package com.noframe.laboratory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.laboratory.entity.BlogLab;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlogLabMapper extends BaseMapper<BlogLab> {

    @Update("UPDATE blog_lab SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
