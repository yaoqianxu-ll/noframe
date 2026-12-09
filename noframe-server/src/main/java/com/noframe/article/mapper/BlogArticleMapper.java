package com.noframe.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.article.entity.BlogArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BlogArticleMapper extends BaseMapper<BlogArticle> {

    /**
     * 阅读量自增：不触发 update_time 自动填充。
     */
    @Update("UPDATE blog_article SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
