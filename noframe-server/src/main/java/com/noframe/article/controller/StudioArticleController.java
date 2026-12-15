package com.noframe.article.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.dto.ArticleJoinRequest;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.service.ArticleCollabService;
import com.noframe.article.service.ArticleService;
import com.noframe.article.service.ArticleVersionService;
import com.noframe.article.vo.ArticleCollaboratorVO;
import com.noframe.article.vo.ArticleInviteVO;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 创作中心文章接口。
 */
@RestController
@RequestMapping("/api/v1/studio/articles")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "创作中心-文章")
public class StudioArticleController {

    private final ArticleService articleService;
    private final ArticleCollabService articleCollabService;
    private final ArticleVersionService articleVersionService;

    @GetMapping
    @Operation(summary = "我的 / 协作文章分页")
    public Result<PageResult<ArticleVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer reviewStatus,
            @RequestParam(required = false) String keyword) {
        return Result.ok(articleService.pageStudio(StpUtil.getLoginIdAsLong(), page, pageSize,
                status, reviewStatus, keyword));
    }

    @GetMapping("/stats")
    @Operation(summary = "创作中心统计")
    public Result<java.util.Map<String, Long>> stats() {
        return Result.ok(articleService.studioStats(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "文章详情（作者 / 协作者）")
    public Result<ArticleVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.detailForUser(id, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping
    @Operation(summary = "新建文章（status=1 提交审核）")
    public Result<ArticleVO> create(@Valid @RequestBody ArticleRequest request) {
        return Result.ok(articleService.createByUser(request, StpUtil.getLoginIdAsLong()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑文章（status=1 重新提交审核）")
    public Result<ArticleVO> update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request) {
        return Result.ok(articleService.updateByUser(id, request, StpUtil.getLoginIdAsLong()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除文章（仅作者）")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.deleteByUser(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @GetMapping("/{id}/invite-code")
    @Operation(summary = "查询仍有效的协作邀请码（仅作者）")
    public Result<ArticleInviteVO> activeInviteCode(@PathVariable Long id) {
        return Result.ok(articleCollabService.activeInvite(id, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/{id}/invite-code")
    @Operation(summary = "生成协作邀请码（仅作者）")
    public Result<ArticleInviteVO> inviteCode(@PathVariable Long id) {
        return Result.ok(articleCollabService.generate(id, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/join")
    @Operation(summary = "使用邀请码加入协作")
    public Result<ArticleVO> join(@Valid @RequestBody ArticleJoinRequest request) {
        return Result.ok(articleCollabService.join(request.getCode(), StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}/collaborators")
    @Operation(summary = "协作者列表")
    public Result<List<ArticleCollaboratorVO>> collaborators(@PathVariable Long id) {
        return Result.ok(articleCollabService.listCollaborators(id, StpUtil.getLoginIdAsLong()));
    }

    @DeleteMapping("/{id}/collaborators/{userId}")
    @Operation(summary = "移除协作者（仅作者）")
    public Result<Void> removeCollaborator(@PathVariable Long id, @PathVariable Long userId) {
        articleCollabService.removeCollaborator(id, userId, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "文章版本历史列表")
    public Result<List<ArticleVersionVO>> versions(@PathVariable Long id) {
        return Result.ok(articleVersionService.listForStudio(id, StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}/versions/{versionId}")
    @Operation(summary = "文章版本详情")
    public Result<ArticleVersionVO> versionDetail(@PathVariable Long id, @PathVariable Long versionId) {
        return Result.ok(articleVersionService.detailForStudio(id, versionId, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/{id}/versions/{versionId}/rollback")
    @Operation(summary = "回滚到指定版本")
    public Result<ArticleVO> rollback(@PathVariable Long id, @PathVariable Long versionId) {
        return Result.ok(articleService.rollbackByUser(id, versionId, StpUtil.getLoginIdAsLong()));
    }
}
