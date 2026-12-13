package com.noframe.backup.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.backup.entity.SysScheduledTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 定时任务 Mapper。
 */
@Mapper
public interface SysScheduledTaskMapper extends BaseMapper<SysScheduledTask> {
}
