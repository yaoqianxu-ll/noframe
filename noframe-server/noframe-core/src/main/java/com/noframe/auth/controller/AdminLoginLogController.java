package com.noframe.auth.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.auth.vo.LoginLogVO;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台登录日志接口。
 */
@RestController
@RequestMapping("/api/v1/admin/login-logs")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-登录日志")
public class AdminLoginLogController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "登录日志分页列表")
    public Result<PageResult<LoginLogVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) Integer success) {
        return Result.ok(userService.pageLoginLogs(page, pageSize, email, success));
    }
}
