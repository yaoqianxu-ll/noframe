package com.noframe.newsletter.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.newsletter.dto.NewsletterSubscribeRequest;
import com.noframe.newsletter.dto.NewsletterUnsubscribeRequest;
import com.noframe.newsletter.service.NewsletterService;
import com.noframe.newsletter.vo.NewsletterStatusVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台 Newsletter 订阅接口。
 */
@RestController
@RequestMapping("/api/v1/newsletter")
@RequiredArgsConstructor
@Tag(name = "Newsletter", description = "周报订阅与退订")
public class NewsletterController {

    private final NewsletterService newsletterService;

    @GetMapping("/status")
    @Operation(summary = "获取 Newsletter 启用状态与当前用户的订阅状态")
    public Result<NewsletterStatusVO> status() {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return Result.ok(newsletterService.status(userId));
    }

    @PostMapping("/subscribe")
    @RateLimit(key = "newsletter:subscribe", limit = 10, windowSeconds = 60)
    @Operation(summary = "订阅 Newsletter 周报")
    public Result<NewsletterStatusVO> subscribe(@Valid @RequestBody NewsletterSubscribeRequest request) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return Result.ok(newsletterService.subscribe(request, userId));
    }

    @PostMapping("/unsubscribe")
    @RateLimit(key = "newsletter:unsubscribe", limit = 10, windowSeconds = 60)
    @Operation(summary = "退订 Newsletter 周报（邮件令牌或登录账号）")
    public Result<Void> unsubscribe(@Valid @RequestBody NewsletterUnsubscribeRequest request) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        newsletterService.unsubscribe(request, userId);
        return Result.ok();
    }
}
