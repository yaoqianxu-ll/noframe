package com.noframe.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.article.entity.BlogArticleTag;
import com.noframe.tag.entity.BlogTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BlogArticleTagMapper extends BaseMapper<BlogArticleTag> {

    @Select("""
            SELECT t.* FROM blog_tag t
            INNER JOIN blog_article_tag at ON t.id = at.tag_id
            WHERE at.article_id = #{articleId}
            ORDER BY t.id
            """)
    List<BlogTag> selectTagsByArticleId(@Param("articleId") Long articleId);

    @Select("SELECT article_id FROM blog_article_tag WHERE tag_id = #{tagId}")
    List<Long> selectArticleIdsByTagId(@Param("tagId") Long tagId);
}
