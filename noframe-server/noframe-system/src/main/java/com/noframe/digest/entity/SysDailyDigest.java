package com.noframe.digest.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 站长日报：每日访问量、热门文章、待审内容与异常数汇总。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_daily_digest")
public class SysDailyDigest extends BaseEntity {

    /** 日报日期（唯一） */
    private LocalDate digestDate;

    /** 当日访问量 */
    private Long visitCount;

    /** 当日独立访客数（按 IP 去重） */
    private Long uniqueVisitorCount;

    /** 热门文章 JSON：[{id,title,viewCount}] */
    private String topArticles;

    /** 待审核文章数 */
    private Integer pendingArticles;

    /** 待审核评论数 */
    private Integer pendingComments;

    /** 待审核留言数 */
    private Integer pendingGuestbook;

    /** 待审核提问数 */
    private Integer pendingQuestions;

    /** 待验证 Webmention 数 */
    private Integer pendingWebmentions;

    /** 近 24 小时异常数（失败登录 + 失败 / 异常操作日志） */
    private Integer errorCount;

    /** 渲染后的日报正文 HTML */
    private String contentHtml;

    /** 纯文本摘要 */
    private String summary;

    /** 邮件是否发送成功：1 是，0 否 */
    private Integer sentEmail;
}
