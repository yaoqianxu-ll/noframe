package com.noframe.statistics.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 公开数据面板 / 年度写作报告。
 */
@Data
@Schema(description = "公开数据统计")
public class PublicStatsVO {

    /** 年度报告年份，为空表示全站累计 */
    private Integer year;

    private Totals totals;

    private List<DayStat> days;

    private List<MonthStat> months;

    private List<NameCount> tags;

    private List<NameCount> categories;

    private List<ContentBrief> topArticles;

    private Reading reading;

    private Streak streak;

    private List<Integer> years;

    private ContentBrief firstContent;

    private ContentBrief lastContent;

    private String generatedAt;

    @Data
    @Schema(description = "内容数量与字词统计")
    public static class Totals {

        private Integer articles;

        private Integer notes;

        private Integer projects;

        private Integer labs;

        private Long words;

        private Long views;
    }

    @Data
    @Schema(description = "每日写作量")
    public static class DayStat {

        private String date;

        private Integer count;

        private Long words;
    }

    @Data
    @Schema(description = "每月写作量")
    public static class MonthStat {

        private String month;

        private Integer count;

        private Long words;
    }

    @Data
    @Schema(description = "名称与数量")
    public static class NameCount {

        private String name;

        private Long count;
    }

    @Data
    @Schema(description = "内容摘要")
    public static class ContentBrief {

        private String type;

        private Long id;

        private String title;

        private String slug;

        private String date;

        private Long words;

        private Long views;
    }

    @Data
    @Schema(description = "文章阅读数据")
    public static class Reading {

        private Long readCount;

        private Double averageSeconds;

        private Double completionRate;
    }

    @Data
    @Schema(description = "连续写作天数")
    public static class Streak {

        private Integer current;

        private Integer longest;
    }
}
