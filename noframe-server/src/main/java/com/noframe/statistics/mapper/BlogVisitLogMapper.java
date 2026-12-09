package com.noframe.statistics.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.noframe.statistics.entity.BlogVisitLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface BlogVisitLogMapper extends BaseMapper<BlogVisitLog> {

    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS day, COUNT(*) AS count
            FROM blog_visit_log
            WHERE create_time >= #{start}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            ORDER BY day
            """)
    List<Map<String, Object>> selectDailyTrend(@Param("start") LocalDateTime start);
}
