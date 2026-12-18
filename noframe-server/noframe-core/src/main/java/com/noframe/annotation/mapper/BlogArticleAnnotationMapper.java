package com.noframe.annotation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.annotation.entity.BlogArticleAnnotation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogArticleAnnotationMapper extends BaseMapper<BlogArticleAnnotation> {
}
