package com.noframe.webmention.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 后台 Webmention 管理 VO。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "后台 Webmention")
public class AdminWebmentionVO extends WebmentionVO {

    private Long articleId;

    private String articleTitle;

    /** 被提及的目标地址（本站文章 URL） */
    private String targetUrl;

    /** 0 待验证，1 已验证展示，2 已拒绝 */
    private Integer status;
}
