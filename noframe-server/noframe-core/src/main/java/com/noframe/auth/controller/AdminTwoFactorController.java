package com.noframe.auth.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.auth.dto.TwoFactorCodeRequest;
import com.noframe.auth.dto.TwoFactorDisableRequest;
import com.noframe.auth.service.TwoFactorService;
import com.noframe.auth.vo.TwoFactorEnableVO;
import com.noframe.auth.vo.TwoFactorSetupVO;
import com.noframe.auth.vo.TwoFactorStatusVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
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
 * 管理端两步验证设置。
 */
@RestController
@RequestMapping("/api/v1/admin/2fa")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-两步验证")
public class AdminTwoFactorController {

    private final TwoFactorService twoFactorService;

    @GetMapping("/status")
    @Operation(summary = "两步验证状态")
    public Result<TwoFactorStatusVO> status() {
        return Result.ok(twoFactorService.status(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/setup")
    @RateLimit(key = "admin:2fa:setup", limit = 10, windowSeconds = 60, byUser = true)
    @Operation(summary = "生成待确认密钥与扫码 URI")
    public Result<TwoFactorSetupVO> setup() {
        return Result.ok(twoFactorService.setup(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/enable")
    @RateLimit(key = "admin:2fa:enable", limit = 10, windowSeconds = 60, byUser = true)
    @Operation(summary = "校验动态码并启用两步验证")
    public Result<TwoFactorEnableVO> enable(@Valid @RequestBody TwoFactorCodeRequest request) {
        return Result.ok(twoFactorService.enable(StpUtil.getLoginIdAsLong(), request.getCode()));
    }

    @PostMapping("/disable")
    @RateLimit(key = "admin:2fa:disable", limit = 10, windowSeconds = 60, byUser = true)
    @Operation(summary = "关闭两步验证（需密码与动态码）")
    public Result<Void> disable(@Valid @RequestBody TwoFactorDisableRequest request) {
        twoFactorService.disable(StpUtil.getLoginIdAsLong(), request.getPassword(), request.getCode());
        return Result.ok();
    }

    @PostMapping("/recovery-codes")
    @RateLimit(key = "admin:2fa:recovery", limit = 10, windowSeconds = 60, byUser = true)
    @Operation(summary = "重新生成恢复码（旧恢复码立即失效）")
    public Result<TwoFactorEnableVO> regenerateRecoveryCodes(
            @Valid @RequestBody TwoFactorDisableRequest request) {
        return Result.ok(twoFactorService.regenerateRecoveryCodes(
                StpUtil.getLoginIdAsLong(), request.getPassword(), request.getCode()));
    }
}
