package com.noframe.statistics.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 公开数据面板聚合查询。
 */
@Mapper
public interface PublicStatsMapper {

    @Select("""
            SELECT t.name AS name, COUNT(*) AS cnt
            FROM blog_tag t
            INNER JOIN (
                SELECT at.tag_id FROM blog_article_tag at
                INNER JOIN blog_article a ON a.id = at.article_id
                WHERE a.status = 1 AND a.review_status = 2
                UNION ALL
                SELECT nt.tag_id FROM blog_note_tag nt
                INNER JOIN blog_note n ON n.id = nt.note_id
                WHERE n.status = 1
                UNION ALL
                SELECT pt.tag_id FROM blog_project_tag pt
                INNER JOIN blog_project p ON p.id = pt.project_id
                WHERE p.status = 1
            ) x ON x.tag_id = t.id
            GROUP BY t.id, t.name
            ORDER BY cnt DESC, t.name
            LIMIT 20
            """)
    List<Map<String, Object>> selectTagStats();

    @Select("""
            SELECT c.name AS name, COUNT(*) AS cnt
            FROM blog_category c
            INNER JOIN (
                SELECT category_id FROM blog_article
                WHERE status = 1 AND review_status = 2 AND category_id IS NOT NULL
                UNION ALL
                SELECT category_id FROM blog_note
                WHERE status = 1 AND category_id IS NOT NULL
            ) x ON x.category_id = c.id
            GROUP BY c.id, c.name
            ORDER BY cnt DESC, c.name
            """)
    List<Map<String, Object>> selectCategoryStats();

    @Select("""
            SELECT t.name AS name, COUNT(*) AS cnt
            FROM blog_tag t
            INNER JOIN (
                SELECT at.tag_id FROM blog_article_tag at
                INNER JOIN blog_article a ON a.id = at.article_id
                WHERE a.status = 1 AND a.review_status = 2 AND YEAR(a.publish_time) = #{year}
                UNION ALL
                SELECT nt.tag_id FROM blog_note_tag nt
                INNER JOIN blog_note n ON n.id = nt.note_id
                WHERE n.status = 1 AND YEAR(n.publish_time) = #{year}
            ) x ON x.tag_id = t.id
            GROUP BY t.id, t.name
            ORDER BY cnt DESC, t.name
            LIMIT 20
            """)
    List<Map<String, Object>> selectTagStatsByYear(@Param("year") int year);

    @Select("""
            SELECT c.name AS name, COUNT(*) AS cnt
            FROM blog_category c
            INNER JOIN (
                SELECT category_id FROM blog_article
                WHERE status = 1 AND review_status = 2 AND category_id IS NOT NULL
                  AND YEAR(publish_time) = #{year}
                UNION ALL
                SELECT category_id FROM blog_note
                WHERE status = 1 AND category_id IS NOT NULL
                  AND YEAR(publish_time) = #{year}
            ) x ON x.category_id = c.id
            GROUP BY c.id, c.name
            ORDER BY cnt DESC, c.name
            """)
    List<Map<String, Object>> selectCategoryStatsByYear(@Param("year") int year);
}
