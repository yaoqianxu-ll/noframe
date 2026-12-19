package com.noframe.digest.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 站长日报列表项。
 */
@Data
@Schema(description = "站长日报列表项")
public class DailyDigestVO {

    @Schema(description = "日报 ID")
    private Long id;

    @Schema(description = "日报日期")
    private LocalDate digestDate;

    @Schema(description = "当日访问量")
    private Long visitCount;

    @Schema(description = "当日独立访客数")
    private Long uniqueVisitorCount;

    @Schema(description = "热门文章 Top5")
    private List<DigestTopArticleVO> topArticles;

    @Schema(description = "待审核文章数")
    private Integer pendingArticles;

    @Schema(description = "待审核评论数")
    private Integer pendingComments;

    @Schema(description = "待审核留言数")
    private Integer pendingGuestbook;

    @Schema(description = "待审核提问数")
    private Integer pendingQuestions;

    @Schema(description = "待验证 Webmention 数")
    private Integer pendingWebmentions;

    @Schema(description = "近 24 小时异常数")
    private Integer errorCount;

    @Schema(description = "纯文本摘要")
    private String summary;

    @Schema(description = "邮件是否已发送：1 是，0 否")
    private Integer sentEmail;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
