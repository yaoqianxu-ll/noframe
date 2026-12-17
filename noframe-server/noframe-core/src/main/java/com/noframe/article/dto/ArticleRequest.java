package com.noframe.article.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章新增 / 编辑请求。
 */
@Data
@Schema(description = "文章数据")
public class ArticleRequest {

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题不能超过200个字符")
    private String title;

    @Size(max = 255, message = "副标题不能超过255个字符")
    private String subtitle;

    @Size(max = 200, message = "Slug 不能超过200个字符")
    @Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Slug 只能包含小写字母、数字与中划线")
    private String slug;

    @Size(max = 500, message = "封面地址过长")
    private String cover;

    @Size(max = 500, message = "摘要不能超过500个字符")
    private String summary;

    private String content;

    private Long categoryId;

    /** 所属专栏 ID，为空表示不属于任何专栏 */
    private Long seriesId;

    /** 专栏内排序（升序），为空按 0 处理 */
    private Integer seriesSort;

    private List<Long> tagIds;

    @Min(value = 0, message = "状态值不正确")
    @Max(value = 3, message = "状态值不正确")
    private Integer status = 0;

    /** 预约发布时间（管理端 status=3，或创作中心提交审核时附带） */
    private LocalDateTime scheduledPublishTime;

    @Min(value = 0, message = "置顶值不正确")
    @Max(value = 1, message = "置顶值不正确")
    private Integer isTop = 0;

    @Min(value = 0, message = "推荐值不正确")
    @Max(value = 1, message = "推荐值不正确")
    private Integer isRecommend = 0;

    @Size(max = 200, message = "SEO 标题过长")
    private String seoTitle;

    @Size(max = 500, message = "SEO 描述过长")
    private String seoDescription;

    @Size(max = 255, message = "SEO 关键词过长")
    private String seoKeywords;
}
