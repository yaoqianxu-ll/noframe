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

    /**
     * 统计 [start, end) 区间内的访问量（用于站长日报）。
     */
    @Select("""
            SELECT COUNT(*)
            FROM blog_visit_log
            WHERE create_time >= #{start} AND create_time < #{end}
            """)
    long countVisits(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 统计 [start, end) 区间内的独立访客数（按 IP 去重，忽略空 IP）。
     */
    @Select("""
            SELECT COUNT(DISTINCT ip)
            FROM blog_visit_log
            WHERE create_time >= #{start} AND create_time < #{end}
              AND ip IS NOT NULL AND ip <> ''
            """)
    long countDistinctVisitors(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
