package com.noframe.friendlink.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.friendlink.dto.FriendLinkStatusRequest;
import com.noframe.friendlink.dto.FriendLinkUpdateRequest;
import com.noframe.friendlink.service.FriendLinkService;
import com.noframe.friendlink.vo.AdminFriendLinkVO;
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
 * 后台友链管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/friend-links")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-友链")
public class AdminFriendLinkController {

    private final FriendLinkService friendLinkService;

    @GetMapping
    @Operation(summary = "友链分页列表")
    public Result<PageResult<AdminFriendLinkVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(friendLinkService.pageAdmin(page, pageSize, status, keyword));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "审核友链（通过 / 拒绝）")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody FriendLinkStatusRequest request) {
        friendLinkService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑友链")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody FriendLinkUpdateRequest request) {
        friendLinkService.update(id, request);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除友链")
    public Result<Void> delete(@PathVariable Long id) {
        friendLinkService.delete(id);
        return Result.ok();
    }
}
