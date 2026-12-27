package com.noframe.user.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.user.dto.UpdateUserRoleRequest;
import com.noframe.user.dto.UpdateUserStatusRequest;
import com.noframe.user.service.UserService;
import com.noframe.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台用户管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-用户管理")
public class AdminUserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "用户分页列表")
    public Result<PageResult<UserVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.ok(userService.pageUsers(page, pageSize, keyword, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "用户详情")
    public Result<UserVO> detail(@PathVariable Long id) {
        return Result.ok(userService.getUser(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "启用 / 禁用用户")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody UpdateUserStatusRequest request) {
        userService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "调整用户角色（仅超级管理员）")
    public Result<Void> updateRole(@PathVariable Long id,
                                   @Valid @RequestBody UpdateUserRoleRequest request) {
        userService.updateRole(id, request.getRoleCode());
        return Result.ok();
    }
}
