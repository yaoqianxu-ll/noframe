package com.noframe.user.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.user.service.UserProfileService;
import com.noframe.user.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户主页接口（仅登录用户可见）。
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
@Tag(name = "用户主页")
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping("/me/articles")
    @SaCheckLogin
    @Operation(summary = "我发布的文章")
    public Result<PageResult<ArticleVO>> myArticles(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(userProfileService.pagePublishedArticles(StpUtil.getLoginIdAsLong(), page, pageSize));
    }

    @GetMapping("/{id}")
    @SaCheckLogin
    @Operation(summary = "用户主页信息（需登录）")
    public Result<UserProfileVO> profile(@PathVariable Long id) {
        return Result.ok(userProfileService.getProfile(id));
    }

    @GetMapping("/{id}/articles")
    @SaCheckLogin
    @Operation(summary = "用户发布的文章（需登录）")
    public Result<PageResult<ArticleVO>> articles(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(userProfileService.pagePublishedArticles(id, page, pageSize));
    }
}
