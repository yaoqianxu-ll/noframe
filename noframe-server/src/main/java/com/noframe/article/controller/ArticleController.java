package com.noframe.article.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.dto.ArticleReadRequest;
import com.noframe.article.service.ArticleCollabService;
import com.noframe.article.service.ArticleReadingService;
import com.noframe.article.service.ArticleService;
import com.noframe.article.vo.AdjacentArticlesVO;
import com.noframe.article.vo.ArticleCollaboratorVO;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文章公开接口。
 */
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
@Validated
@Tag(name = "文章")
public class ArticleController {

    private final ArticleService articleService;
    private final ArticleCollabService articleCollabService;
    private final ArticleReadingService articleReadingService;

    @GetMapping
    @Operation(summary = "文章分页列表（仅已发布）")
    public Result<PageResult<ArticleVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean recommend) {
        return Result.ok(articleService.pagePublic(page, pageSize, categoryId, tagId, keyword, recommend));
    }

    @GetMapping("/search")
    @Operation(summary = "关键词搜索文章")
    public Result<PageResult<ArticleVO>> search(
            @RequestParam @NotBlank(message = "搜索关键词不能为空") String keyword,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(articleService.searchPublic(page, pageSize, keyword));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "按 Slug 获取文章详情")
    public Result<ArticleVO> detailBySlug(@PathVariable String slug) {
        return Result.ok(articleService.publicDetailBySlug(slug));
    }

    @GetMapping("/{id}")
    @Operation(summary = "按 ID 获取文章详情")
    public Result<ArticleVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.publicDetailById(id));
    }

    @GetMapping("/{id}/collaborators")
    @Operation(summary = "文章共创者列表")
    public Result<java.util.List<ArticleCollaboratorVO>> collaborators(@PathVariable Long id) {
        return Result.ok(articleCollabService.listPublicCollaborators(id));
    }

    @PostMapping("/{id}/reading")
    @RateLimit(key = "article:reading", limit = 120, windowSeconds = 60)
    @Operation(summary = "上报文章阅读时长与进度")
    public Result<Void> reportReading(@PathVariable Long id, @Valid @RequestBody ArticleReadRequest request) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        articleReadingService.record(id, request, userId);
        return Result.ok();
    }

    @GetMapping("/{id}/related")
    @Operation(summary = "相关文章推荐")
    public Result<List<ArticleVO>> related(@PathVariable Long id,
                                           @RequestParam(defaultValue = "4") @Min(1) @Max(12) int limit) {
        return Result.ok(articleService.relatedArticles(id, limit));
    }

    @GetMapping("/{id}/adjacent")
    @Operation(summary = "文章上一篇 / 下一篇导航")
    public Result<AdjacentArticlesVO> adjacent(@PathVariable Long id) {
        return Result.ok(articleService.adjacentArticles(id));
    }

    @GetMapping("/hot")
    @Operation(summary = "热门文章排行")
    public Result<List<ArticleVO>> hot(@RequestParam(defaultValue = "10") @Min(1) @Max(20) int limit) {
        return Result.ok(articleService.hotArticles(limit));
    }
}
