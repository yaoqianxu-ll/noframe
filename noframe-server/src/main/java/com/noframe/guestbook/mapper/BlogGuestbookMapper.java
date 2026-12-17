package com.noframe.guestbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.guestbook.entity.BlogGuestbook;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface BlogGuestbookMapper extends BaseMapper<BlogGuestbook> {
}
