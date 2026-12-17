package com.noframe.article.vo;

import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章 VO。
 */
@Data
@Schema(description = "文章")
public class ArticleVO {

    private Long id;

    private String title;

    private String subtitle;

    private String slug;

    private String cover;

    private String summary;

    private String content;

    private Long categoryId;

    private String categoryName;

    private String categorySlug;

    /** 所属专栏 ID */
    private Long seriesId;

    /** 专栏内排序（升序） */
    private Integer seriesSort;

    private String seriesTitle;

    private String seriesSlug;

    private List<TagVO> tags;

    private Long authorId;

    private String authorNickname;

    private String authorAvatar;

    private String authorUsername;

    /** 作者 IP 属地（省份简称） */
    private String location;

    private Integer status;

    private Integer reviewStatus;

    private String reviewRemark;

    private Long reviewerId;

    private LocalDateTime reviewTime;

    private Long collaboratorCount;

    /** OWNER / EDITOR，非协作者为空 */
    private String myRole;

    private Integer isTop;

    private Integer isRecommend;

    private Long viewCount;

    private Long likeCount;

    private Long favoriteCount;

    private Long commentCount;

    /** 阅读统计次数 */
    private Long readCount;

    private Long totalReadSeconds;

    private Long completeReadCount;

    /** 平均阅读时长（秒） */
    private Double avgReadSeconds;

    /** 完读率（0-100） */
    private Double completionRate;

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private LocalDateTime publishTime;

    /** 预约发布时间 */
    private LocalDateTime scheduledPublishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
