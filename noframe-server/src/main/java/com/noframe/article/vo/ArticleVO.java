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

    private List<TagVO> tags;

    private Long authorId;

    private String authorNickname;

    private String authorAvatar;

    private String authorUsername;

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

    private String seoTitle;

    private String seoDescription;

    private String seoKeywords;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
