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

    @Update("UPDATE blog_article SET like_count = GREATEST(like_count + #{delta}, 0) WHERE id = #{id}")
    int changeLikeCount(@Param("id") Long id, @Param("delta") int delta);

    @Update("UPDATE blog_article SET favorite_count = GREATEST(favorite_count + #{delta}, 0) WHERE id = #{id}")
    int changeFavoriteCount(@Param("id") Long id, @Param("delta") int delta);

    @Update("UPDATE blog_article SET comment_count = GREATEST(comment_count + #{delta}, 0) WHERE id = #{id}")
    int changeCommentCount(@Param("id") Long id, @Param("delta") int delta);
}
