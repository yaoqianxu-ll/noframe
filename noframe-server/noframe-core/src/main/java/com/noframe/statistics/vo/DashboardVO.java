package com.noframe.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 仪表盘总览数据。
 */
@Data
@Schema(description = "仪表盘数据")
public class DashboardVO {

    private long articleCount;

    private long publishedArticleCount;

    private long userCount;

    private long commentCount;

    private long pendingCommentCount;

    private long projectCount;

    private long labCount;

    private long noteCount;

    private long fileCount;

    private long totalVisits;

    private long todayVisits;

    /** 阅读统计总次数 */
    private long readingCount;

    /** 平均阅读时长（秒） */
    private double averageReadSeconds;

    /** 完读率（0-100） */
    private double completionRate;

    private List<VisitTrendVO> visitTrend;

    private List<ArticleRankVO> articleRanking;

    private List<ContentStatVO> contentDistribution;

    private List<RecentUserVO> recentUsers;

    private List<RecentCommentVO> recentComments;

    private List<RecentOperationVO> recentOperations;

    @Data
    public static class VisitTrendVO {
        private String day;
        private long count;
    }

    @Data
    public static class ArticleRankVO {
        private Long id;
        private String title;
        private Long viewCount;
    }

    @Data
    public static class ContentStatVO {
        private String name;
        private long value;
    }

    @Data
    public static class RecentUserVO {
        private Long id;
        private String nickname;
        private String email;
        private LocalDateTime createTime;
    }

    @Data
    public static class RecentCommentVO {
        private Long id;
        private String articleTitle;
        private String nickname;
        private String content;
        private Integer status;
        private LocalDateTime createTime;
    }

    @Data
    public static class RecentOperationVO {
        private Long id;
        private String username;
        private String operation;
        private LocalDateTime createTime;
    }
}
