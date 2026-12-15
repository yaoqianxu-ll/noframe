package com.noframe.push.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.push.dto.PushSubscribeRequest;
import com.noframe.push.dto.PushUnsubscribeRequest;
import com.noframe.push.service.WebPushService;
import com.noframe.push.vo.PushPublicConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台 PWA Web Push 接口。
 */
@RestController
@RequestMapping("/api/v1/push")
@RequiredArgsConstructor
@Tag(name = "Web Push", description = "PWA 新文章推送订阅")
public class PushController {

    private final WebPushService webPushService;

    @GetMapping("/config")
    @Operation(summary = "获取 Web Push 公开配置（VAPID 公钥）")
    public Result<PushPublicConfigVO> config() {
        return Result.ok(webPushService.publicConfig());
    }

    @PostMapping("/subscribe")
    @RateLimit(key = "push:subscribe", limit = 10, windowSeconds = 60)
    @Operation(summary = "保存浏览器 Push 订阅")
    public Result<Void> subscribe(@Valid @RequestBody PushSubscribeRequest request,
                                  HttpServletRequest servletRequest) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        webPushService.subscribe(request, userId, servletRequest.getHeader("User-Agent"));
        return Result.ok();
    }

    @PostMapping("/unsubscribe")
    @RateLimit(key = "push:unsubscribe", limit = 10, windowSeconds = 60)
    @Operation(summary = "取消浏览器 Push 订阅")
    public Result<Void> unsubscribe(@Valid @RequestBody PushUnsubscribeRequest request) {
        webPushService.unsubscribe(request.getEndpoint());
        return Result.ok();
    }
}
