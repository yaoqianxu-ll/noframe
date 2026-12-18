package com.noframe.webmention.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前台文章页展示的 Webmention 提及。
 */
@Data
@Schema(description = "Webmention 提及")
public class WebmentionVO {

    private Long id;

    /** 提及来源页面地址（外链） */
    private String sourceUrl;

    /** 来源作者名 */
    private String authorName;

    /** 来源作者主页地址 */
    private String authorUrl;

    /** 来源内容摘要 */
    private String contentExcerpt;

    /** mention / reply / like / repost */
    private String mentionType;

    /** 验证通过时间 */
    private LocalDateTime verifiedAt;

    private LocalDateTime createTime;
}
