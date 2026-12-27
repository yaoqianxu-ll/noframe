package com.noframe.guestbook.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.guestbook.dto.GuestbookReplyRequest;
import com.noframe.guestbook.dto.GuestbookStatusRequest;
import com.noframe.guestbook.service.GuestbookService;
import com.noframe.guestbook.vo.AdminGuestbookVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台留言板管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/guestbook")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-留言板")
public class AdminGuestbookController {

    private final GuestbookService guestbookService;

    @GetMapping
    @Operation(summary = "留言分页列表")
    public Result<PageResult<AdminGuestbookVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(guestbookService.pageAdmin(page, pageSize, status, keyword));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "审核留言（通过 / 拒绝）")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody GuestbookStatusRequest request) {
        guestbookService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/{id}/reply")
    @Operation(summary = "站长回复留言")
    public Result<Void> reply(@PathVariable Long id, @Valid @RequestBody GuestbookReplyRequest request) {
        guestbookService.reply(id, StpUtil.getLoginIdAsLong(), request.getContent());
        return Result.ok();
    }

    @DeleteMapping("/{id}/reply")
    @Operation(summary = "清除站长回复")
    public Result<Void> clearReply(@PathVariable Long id) {
        guestbookService.clearReply(id);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除留言")
    public Result<Void> delete(@PathVariable Long id) {
        guestbookService.delete(id);
        return Result.ok();
    }
}
