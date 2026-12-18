package com.noframe.webmention.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Webmention 提及：外部站点对本站文章的提及 / 回复 / 点赞 / 转发。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_webmention")
public class BlogWebmention extends BaseEntity {

    /** 被提及的文章 ID */
    private Long articleId;

    /** 提及来源页面地址（外部站点 URL） */
    private String sourceUrl;

    /** 被提及的目标地址（本站文章 URL） */
    private String targetUrl;

    /** 0 待验证，1 已验证展示，2 已拒绝 */
    private Integer status;

    /** mention / reply / like / repost */
    private String mentionType;

    /** 来源作者名，解析失败时回退到页面域名 */
    private String authorName;

    /** 来源作者地址，解析失败时回退到页面域名 */
    private String authorUrl;

    /** 来源内容摘要 */
    private String contentExcerpt;

    /** 验证通过时间 */
    private LocalDateTime verifiedAt;
}
