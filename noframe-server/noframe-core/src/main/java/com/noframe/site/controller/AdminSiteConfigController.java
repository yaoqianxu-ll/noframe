package com.noframe.site.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.observability.AlertWebhookService;
import com.noframe.push.service.WebPushService;
import com.noframe.site.dto.SiteConfigUpdateRequest;
import com.noframe.site.service.SiteConfigService;
import com.noframe.site.vo.SiteConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台站点配置接口。
 */
@RestController
@RequestMapping("/api/v1/admin/site/configs")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-站点配置")
public class AdminSiteConfigController {

    private final SiteConfigService siteConfigService;
    private final AlertWebhookService alertWebhookService;
    private final WebPushService webPushService;

    @GetMapping
    @Operation(summary = "获取全部站点配置")
    public Result<List<SiteConfigVO>> list() {
        return Result.ok(siteConfigService.listAll());
    }

    @PutMapping
    @Operation(summary = "批量更新站点配置")
    public Result<Void> update(@Valid @RequestBody SiteConfigUpdateRequest request) {
        siteConfigService.updateConfigs(request);
        return Result.ok();
    }

    @PostMapping("/alert/test")
    @Operation(summary = "发送测试告警到配置的飞书 / 钉钉机器人")
    public Result<Void> testAlert() {
        alertWebhookService.sendTest();
        return Result.ok();
    }

    @PostMapping("/web-push/generate-keys")
    @Operation(summary = "生成一组新的 VAPID 密钥")
    public Result<java.util.Map<String, String>> generateWebPushKeys() {
        return Result.ok(webPushService.generateKeys());
    }
}
