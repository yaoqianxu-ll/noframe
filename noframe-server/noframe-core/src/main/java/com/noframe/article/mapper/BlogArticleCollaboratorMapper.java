package com.noframe.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.article.entity.BlogArticleCollaborator;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BlogArticleCollaboratorMapper extends BaseMapper<BlogArticleCollaborator> {

    @Select("SELECT article_id FROM blog_article_collaborator WHERE user_id = #{userId}")
    List<Long> selectArticleIdsByUserId(@Param("userId") Long userId);

    @Select("SELECT user_id FROM blog_article_collaborator WHERE article_id = #{articleId}")
    List<Long> selectUserIdsByArticleId(@Param("articleId") Long articleId);
}
