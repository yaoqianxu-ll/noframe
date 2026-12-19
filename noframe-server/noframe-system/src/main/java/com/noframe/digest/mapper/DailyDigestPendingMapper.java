package com.noframe.digest.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 站长日报待审计数查询。
 *
 * <p>留言板（blog_guestbook）与提问箱（blog_question）的实体 / Mapper 位于 noframe-community 模块，
 * 而日报所在的 noframe-system 只依赖 noframe-core，因此这里用只读聚合查询跨模块读取计数，
 * 仅统计数量、不涉及对方实体的读写逻辑。</p>
 */
@Mapper
public interface DailyDigestPendingMapper {

    @Select("SELECT COUNT(*) FROM blog_guestbook WHERE status = 0")
    long countPendingGuestbook();

    @Select("SELECT COUNT(*) FROM blog_question WHERE status = 0")
    long countPendingQuestions();
}
