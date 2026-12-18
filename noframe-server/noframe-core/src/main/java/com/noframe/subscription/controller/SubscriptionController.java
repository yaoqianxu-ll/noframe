package com.noframe.subscription.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.subscription.dto.SubscriptionRequest;
import com.noframe.subscription.service.SubscriptionService;
import com.noframe.subscription.vo.SubscriptionStatusVO;
import com.noframe.subscription.vo.SubscriptionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 专栏 / 标签订阅接口。
 */
@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "订阅", description = "按专栏 / 标签订阅更新")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping
    @RateLimit(key = "subscription:subscribe", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "订阅专栏或标签（幂等）")
    public Result<SubscriptionStatusVO> subscribe(@Valid @RequestBody SubscriptionRequest request) {
        return Result.ok(subscriptionService.subscribe(
                StpUtil.getLoginIdAsLong(), request.getTargetType(), request.getTargetId()));
    }

    @DeleteMapping
    @RateLimit(key = "subscription:unsubscribe", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "取消订阅专栏或标签（幂等）")
    public Result<Void> unsubscribe(@RequestParam @NotBlank(message = "订阅目标类型不能为空") String targetType,
                                    @RequestParam @NotNull(message = "订阅目标 ID 不能为空")
                                    @Positive(message = "订阅目标 ID 不合法") Long targetId) {
        subscriptionService.unsubscribe(StpUtil.getLoginIdAsLong(), targetType, targetId);
        return Result.ok();
    }

    @GetMapping("/status")
    @Operation(summary = "当前用户对某专栏 / 标签的订阅状态")
    public Result<SubscriptionStatusVO> status(@RequestParam @NotBlank(message = "订阅目标类型不能为空") String targetType,
                                               @RequestParam @NotNull(message = "订阅目标 ID 不能为空")
                                               @Positive(message = "订阅目标 ID 不合法") Long targetId) {
        return Result.ok(subscriptionService.status(StpUtil.getLoginIdAsLong(), targetType, targetId));
    }

    @GetMapping("/mine")
    @Operation(summary = "我的订阅列表")
    public Result<List<SubscriptionVO>> mine() {
        return Result.ok(subscriptionService.mine(StpUtil.getLoginIdAsLong()));
    }
}
