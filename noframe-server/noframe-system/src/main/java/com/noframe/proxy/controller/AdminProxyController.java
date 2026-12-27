package com.noframe.proxy.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.proxy.dto.ProxySelectRequest;
import com.noframe.proxy.service.ProxyService;
import com.noframe.proxy.vo.ProxyStatusVO;
import com.noframe.proxy.vo.ProxyTrafficVO;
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

import java.util.Map;

/**
 * 后台代理节点控制接口。
 */
@RestController
@RequestMapping("/api/v1/admin/proxy")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-代理节点")
public class AdminProxyController {

    private final ProxyService proxyService;

    @GetMapping("/status")
    @Operation(summary = "获取代理节点与当前出口状态")
    public Result<ProxyStatusVO> status() {
        return Result.ok(proxyService.status());
    }

    @PutMapping("/select")
    @Operation(summary = "切换代理出口节点（AUTO 或具体节点）")
    public Result<Void> select(@Valid @RequestBody ProxySelectRequest request) {
        proxyService.select(request.getName());
        return Result.ok();
    }

    @PostMapping("/test")
    @Operation(summary = "测试全部代理节点延迟")
    public Result<Map<String, Integer>> test() {
        return Result.ok(proxyService.testDelays());
    }

    @GetMapping("/traffic")
    @Operation(summary = "获取代理累计流量、实时速率与活跃连接")
    public Result<ProxyTrafficVO> traffic() {
        return Result.ok(proxyService.traffic());
    }
}
