package com.noframe.webhook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.webhook.entity.UserWebhook;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserWebhookMapper extends BaseMapper<UserWebhook> {
}
