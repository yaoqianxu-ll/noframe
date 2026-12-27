package com.noframe.notification.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.notification.dto.NoticeRequest;
import com.noframe.notification.service.NoticeService;
import com.noframe.notification.vo.NoticeVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端公告 / 通知接口。
 */
@RestController
@RequestMapping("/api/v1/admin/notices")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-通知管理")
public class AdminNoticeController {

    private final NoticeService noticeService;

    @GetMapping
    @Operation(summary = "通知分页")
    public Result<PageResult<NoticeVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(noticeService.page(page, pageSize, status, keyword));
    }

    @PostMapping
    @Operation(summary = "新建通知草稿")
    public Result<NoticeVO> create(@Valid @RequestBody NoticeRequest request) {
        return Result.ok(noticeService.create(request, StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "通知详情")
    public Result<NoticeVO> detail(@PathVariable Long id) {
        return Result.ok(noticeService.detail(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑通知草稿")
    public Result<NoticeVO> update(@PathVariable Long id, @Valid @RequestBody NoticeRequest request) {
        return Result.ok(noticeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除通知草稿")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/publish")
    @Operation(summary = "发布通知")
    public Result<Void> publish(@PathVariable Long id) {
        noticeService.publish(id, StpUtil.getLoginIdAsLong());
        return Result.ok();
    }

    @PostMapping("/{id}/withdraw")
    @Operation(summary = "撤回通知")
    public Result<Void> withdraw(@PathVariable Long id) {
        noticeService.withdraw(id);
        return Result.ok();
    }
}
