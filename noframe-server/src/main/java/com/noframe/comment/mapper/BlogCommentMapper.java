package com.noframe.comment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.comment.entity.BlogComment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogCommentMapper extends BaseMapper<BlogComment> {
}
