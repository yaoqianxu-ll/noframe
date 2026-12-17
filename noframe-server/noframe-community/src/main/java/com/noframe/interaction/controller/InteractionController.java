package com.noframe.interaction.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.interaction.service.InteractionService;
import com.noframe.interaction.vo.InteractionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点赞与收藏接口。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Validated
@Tag(name = "互动")
public class InteractionController {

    private final InteractionService interactionService;

    @PostMapping("/articles/{id}/like")
    @SaCheckLogin
    @Operation(summary = "点赞文章")
    public Result<Void> like(@PathVariable Long id) {
        interactionService.like(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @DeleteMapping("/articles/{id}/like")
    @SaCheckLogin
    @Operation(summary = "取消点赞")
    public Result<Void> unlike(@PathVariable Long id) {
        interactionService.unlike(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/articles/{id}/favorite")
    @SaCheckLogin
    @Operation(summary = "收藏文章")
    public Result<Void> favorite(@PathVariable Long id) {
        interactionService.favorite(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @DeleteMapping("/articles/{id}/favorite")
    @SaCheckLogin
    @Operation(summary = "取消收藏")
    public Result<Void> unfavorite(@PathVariable Long id) {
        interactionService.unfavorite(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @GetMapping("/articles/{id}/interaction")
    @Operation(summary = "获取点赞 / 收藏状态与计数")
    public Result<InteractionVO> interaction(@PathVariable Long id) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return Result.ok(interactionService.getInteraction(id, userId));
    }

    @GetMapping("/users/me/favorites")
    @SaCheckLogin
    @Operation(summary = "我的收藏文章列表")
    public Result<PageResult<ArticleVO>> myFavorites(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(interactionService.pageFavorites(StpUtil.getLoginIdAsLong(), page, pageSize));
    }
}
