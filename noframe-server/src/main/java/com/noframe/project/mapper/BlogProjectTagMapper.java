package com.noframe.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.project.entity.BlogProjectTag;
import com.noframe.tag.entity.BlogTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BlogProjectTagMapper extends BaseMapper<BlogProjectTag> {

    @Select("""
            SELECT t.* FROM blog_tag t
            INNER JOIN blog_project_tag pt ON t.id = pt.tag_id
            WHERE pt.project_id = #{projectId}
            ORDER BY t.id
            """)
    List<BlogTag> selectTagsByProjectId(@Param("projectId") Long projectId);
}
