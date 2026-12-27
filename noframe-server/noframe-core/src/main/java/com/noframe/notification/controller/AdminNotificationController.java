package com.noframe.notification.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.notification.vo.AdminNotificationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端审核通知接口。
 */
@RestController
@RequestMapping("/api/v1/admin/notifications")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-审核通知")
public class AdminNotificationController {

    private final AdminNotificationService adminNotificationService;

    @GetMapping
    @Operation(summary = "审核通知分页")
    public Result<PageResult<AdminNotificationVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer readStatus) {
        return Result.ok(adminNotificationService.page(StpUtil.getLoginIdAsLong(), page, pageSize, readStatus));
    }

    @GetMapping("/recent")
    @Operation(summary = "最近审核通知")
    public Result<List<AdminNotificationVO>> recent() {
        return Result.ok(adminNotificationService.recent(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "未读审核通知数")
    public Result<Long> unreadCount() {
        return Result.ok(adminNotificationService.unreadCount(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "标记单条已读")
    public Result<Void> markRead(@PathVariable Long id) {
        adminNotificationService.markRead(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }

    @PostMapping("/read-all")
    @Operation(summary = "全部已读")
    public Result<Void> markAllRead() {
        adminNotificationService.markAllRead(StpUtil.getLoginIdAsLong());
        return Result.ok();
    }
}
