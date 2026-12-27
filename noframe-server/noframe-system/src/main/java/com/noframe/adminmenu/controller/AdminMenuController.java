package com.noframe.adminmenu.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.adminmenu.dto.AdminMenuRequest;
import com.noframe.adminmenu.dto.AdminMenuSortRequest;
import com.noframe.adminmenu.dto.AdminMenuStatusRequest;
import com.noframe.adminmenu.service.AdminMenuService;
import com.noframe.adminmenu.vo.AdminMenuVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台菜单管理接口（管理端侧边栏自身，与前台导航隔离）。
 */
@RestController
@RequestMapping("/api/v1/admin/admin-menus")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-后台菜单")
public class AdminMenuController {

    private final AdminMenuService adminMenuService;

    @GetMapping
    @Operation(summary = "获取全部后台菜单树（含隐藏项）")
    public Result<List<AdminMenuVO>> list() {
        return Result.ok(adminMenuService.tree(false));
    }

    @GetMapping("/tree")
    @Operation(summary = "获取启用的后台菜单树（侧边栏使用）")
    public Result<List<AdminMenuVO>> tree() {
        return Result.ok(adminMenuService.tree(true));
    }

    @PostMapping
    @Operation(summary = "新增后台菜单")
    public Result<AdminMenuVO> create(@Valid @RequestBody AdminMenuRequest request) {
        return Result.ok(adminMenuService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑后台菜单")
    public Result<AdminMenuVO> update(@PathVariable Long id, @Valid @RequestBody AdminMenuRequest request) {
        return Result.ok(adminMenuService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除后台菜单（分组会连同子菜单删除）")
    public Result<Void> delete(@PathVariable Long id) {
        adminMenuService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "展示 / 隐藏后台菜单")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody AdminMenuStatusRequest request) {
        adminMenuService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/sort")
    @Operation(summary = "按 ids 顺序重新排序")
    public Result<Void> sort(@Valid @RequestBody AdminMenuSortRequest request) {
        adminMenuService.sort(request);
        return Result.ok();
    }
}
