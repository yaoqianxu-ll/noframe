package com.noframe.webhook.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.Result;
import com.noframe.webhook.dto.WebhookSaveRequest;
import com.noframe.webhook.service.UserWebhookService;
import com.noframe.webhook.vo.UserWebhookVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户文章推送 Webhook 配置接口。
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Tag(name = "文章推送 Webhook")
public class UserWebhookController {

    private final UserWebhookService userWebhookService;

    @GetMapping("/me")
    @SaCheckLogin
    @Operation(summary = "获取当前用户的推送配置")
    public Result<UserWebhookVO> get() {
        return Result.ok(userWebhookService.get(StpUtil.getLoginIdAsLong()));
    }

    @PutMapping("/me")
    @SaCheckLogin
    @Operation(summary = "保存当前用户的推送配置")
    public Result<UserWebhookVO> save(@RequestBody @Valid WebhookSaveRequest request) {
        return Result.ok(userWebhookService.save(StpUtil.getLoginIdAsLong(), request));
    }

    @DeleteMapping("/me")
    @SaCheckLogin
    @Operation(summary = "删除当前用户的推送配置")
    public Result<Void> delete() {
        userWebhookService.delete(StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/me/test")
    @SaCheckLogin
    @Operation(summary = "发送测试消息")
    public Result<Void> test() {
        userWebhookService.test(StpUtil.getLoginIdAsLong());
        return Result.ok();
    }
}
