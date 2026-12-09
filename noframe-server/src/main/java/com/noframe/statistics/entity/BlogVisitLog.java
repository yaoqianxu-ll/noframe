package com.noframe.statistics.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 访问日志。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_visit_log")
public class BlogVisitLog extends BaseEntity {

    private String path;

    private String pageType;

    private Long articleId;

    private Long userId;

    private String ip;

    private String userAgent;

    private String referer;
}
