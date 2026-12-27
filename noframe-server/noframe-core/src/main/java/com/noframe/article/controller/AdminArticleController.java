package com.noframe.article.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.dto.ArticleReviewRequest;
import com.noframe.article.dto.ArticleStatusRequest;
import com.noframe.article.service.ArticleService;
import com.noframe.article.service.ArticleVersionService;
import com.noframe.article.vo.ArticleVO;
import com.noframe.article.vo.ArticleVersionVO;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台文章管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/articles")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-文章管理")
public class AdminArticleController {

    private final ArticleService articleService;
    private final ArticleVersionService articleVersionService;

    @GetMapping
    @Operation(summary = "文章分页列表")
    public Result<PageResult<ArticleVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(articleService.pageAdmin(page, pageSize, status, categoryId, keyword));
    }

    @GetMapping("/reviews")
    @Operation(summary = "文章审核分页（默认待审核）")
    public Result<PageResult<ArticleVO>> reviews(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") @Min(0) @Max(3) Integer reviewStatus) {
        return Result.ok(articleService.pageReviews(page, pageSize, keyword, reviewStatus));
    }

    @PostMapping("/{id}/review")
    @Operation(summary = "审核文章")
    public Result<ArticleVO> review(@PathVariable Long id, @Valid @RequestBody ArticleReviewRequest request) {
        return Result.ok(articleService.review(id, Boolean.TRUE.equals(request.getPass()),
                request.getRemark(), StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "文章详情")
    public Result<ArticleVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.adminDetail(id));
    }

    @PostMapping
    @Operation(summary = "新增文章")
    public Result<ArticleVO> create(@Valid @RequestBody ArticleRequest request) {
        return Result.ok(articleService.create(request, StpUtil.getLoginIdAsLong()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑文章")
    public Result<ArticleVO> update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request) {
        return Result.ok(articleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除文章")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "更新文章状态（草稿 / 发布 / 下线 / 预约发布）")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody ArticleStatusRequest request) {
        articleService.updateStatus(id, request.getStatus(), request.getScheduledPublishTime());
        return Result.ok();
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "文章版本历史列表")
    public Result<java.util.List<ArticleVersionVO>> versions(@PathVariable Long id) {
        return Result.ok(articleVersionService.listForAdmin(id));
    }

    @GetMapping("/{id}/versions/{versionId}")
    @Operation(summary = "文章版本详情")
    public Result<ArticleVersionVO> versionDetail(@PathVariable Long id, @PathVariable Long versionId) {
        return Result.ok(articleVersionService.detailForAdmin(id, versionId));
    }

    @PostMapping("/{id}/versions/{versionId}/rollback")
    @Operation(summary = "回滚到指定版本")
    public Result<ArticleVO> rollback(@PathVariable Long id, @PathVariable Long versionId) {
        return Result.ok(articleService.rollbackAdmin(id, versionId));
    }
}
