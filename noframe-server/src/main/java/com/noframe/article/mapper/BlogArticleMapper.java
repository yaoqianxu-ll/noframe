package com.noframe.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.article.entity.BlogArticle;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogArticleMapper extends BaseMapper<BlogArticle> {
}
