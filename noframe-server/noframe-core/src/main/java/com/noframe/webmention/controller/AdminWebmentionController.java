package com.noframe.webmention.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.webmention.dto.WebmentionStatusRequest;
import com.noframe.webmention.service.WebmentionService;
import com.noframe.webmention.vo.AdminWebmentionVO;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台 Webmention 管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/webmentions")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-Webmention 管理")
public class AdminWebmentionController {

    private final WebmentionService webmentionService;

    @GetMapping
    @Operation(summary = "Webmention 分页列表")
    public Result<PageResult<AdminWebmentionVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(webmentionService.pageAdmin(page, pageSize, status, keyword));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "审核 Webmention（通过 / 拒绝）")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody WebmentionStatusRequest request) {
        webmentionService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除 Webmention")
    public Result<Void> delete(@PathVariable Long id) {
        webmentionService.delete(id);
        return Result.ok();
    }
}
