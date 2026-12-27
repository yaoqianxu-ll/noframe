package com.noframe.site.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.site.dto.BannerRequest;
import com.noframe.site.dto.BannerSortRequest;
import com.noframe.site.dto.BannerStatusRequest;
import com.noframe.site.service.BannerService;
import com.noframe.site.vo.BannerVO;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台 Banner 管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/banners")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-Banner 管理")
public class AdminBannerController {

    private final BannerService bannerService;

    @GetMapping
    @Operation(summary = "Banner 分页列表")
    public Result<PageResult<BannerVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) Integer status) {
        return Result.ok(bannerService.page(page, pageSize, position, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Banner 详情")
    public Result<BannerVO> detail(@PathVariable Long id) {
        return Result.ok(bannerService.detail(id));
    }

    @PostMapping
    @Operation(summary = "新增 Banner")
    public Result<BannerVO> create(@Valid @RequestBody BannerRequest request) {
        return Result.ok(bannerService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑 Banner")
    public Result<BannerVO> update(@PathVariable Long id, @Valid @RequestBody BannerRequest request) {
        return Result.ok(bannerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除 Banner")
    public Result<Void> delete(@PathVariable Long id) {
        bannerService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "启用 / 禁用 Banner")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody BannerStatusRequest request) {
        bannerService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/sort")
    @Operation(summary = "拖拽排序")
    public Result<Void> sort(@Valid @RequestBody BannerSortRequest request) {
        bannerService.sort(request);
        return Result.ok();
    }
}
