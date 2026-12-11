package com.noframe.notification.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.notification.service.NotificationService;
import com.noframe.notification.vo.NotificationVO;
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
 * 用户通知接口。
 */
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "通知中心")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "通知分页")
    public Result<PageResult<NotificationVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer readStatus) {
        return Result.ok(notificationService.pageMine(StpUtil.getLoginIdAsLong(), page, pageSize, readStatus));
    }

    @GetMapping("/recent")
    @Operation(summary = "最近通知")
    public Result<List<NotificationVO>> recent() {
        return Result.ok(notificationService.recent(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "未读通知数")
    public Result<Long> unreadCount() {
        return Result.ok(notificationService.unreadCount(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "标记单条已读")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }

    @PostMapping("/read-all")
    @Operation(summary = "全部已读")
    public Result<Void> markAllRead() {
        notificationService.markAllRead(StpUtil.getLoginIdAsLong());
        return Result.ok();
    }
}
