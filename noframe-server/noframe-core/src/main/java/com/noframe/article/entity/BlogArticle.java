package com.noframe.article.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.noframe.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文章。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("blog_article")
public class BlogArticle extends BaseEntity {

    private String title;

    private String subtitle;

    private String slug;

    private String cover;

    private String summary;

    private String content;

    private Long categoryId;

    /** 所属专栏 ID，为空表示不属于任何专栏 */
    private Long seriesId;

    /** 专栏内排序（升序） */
    private Integer seriesSort;

    private Long authorId;

    /** 0 草稿，1 已发布，2 已下线，3 预约发布 */
    private Integer status;

    /** 0 未提交，1 待审核，2 已通过，3 已拒绝 */
    private Integer reviewStatus;

    private String reviewRemark;

    private Long reviewerId;

    private LocalDateTime reviewTime;

    private Integer isTop;

    private Integer isRecommend;

    private Long viewCount;

    private Long likeCount;

    private Long favoriteCount;

    private Long commentCount;

    /** 阅读统计次数 */
    private Long readCount;

    /** 累计阅读时长（秒） */
    private Long totalReadSeconds;

    /** 完读次数（进度 >= 90%） */
    private Long completeReadCount;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private LocalDateTime publishTime;

    /** 发布 IP 属地（省份），发布时写入后不再变化 */
    private String publishLocation;

    /** 预约发布时间（status=3 时生效） */
    private LocalDateTime scheduledPublishTime;
}
