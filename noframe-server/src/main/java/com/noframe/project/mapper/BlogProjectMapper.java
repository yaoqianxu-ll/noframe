package com.noframe.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.project.entity.BlogProject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlogProjectMapper extends BaseMapper<BlogProject> {

    @Update("UPDATE blog_project SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
