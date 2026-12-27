package com.noframe.menu.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.menu.dto.NavMenuRequest;
import com.noframe.menu.dto.NavMenuSortRequest;
import com.noframe.menu.dto.NavMenuStatusRequest;
import com.noframe.menu.service.NavMenuService;
import com.noframe.menu.vo.NavMenuVO;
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
 * 后台导航菜单管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/nav-menus")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-导航菜单")
public class AdminNavMenuController {

    private final NavMenuService navMenuService;

    @GetMapping
    @Operation(summary = "获取全部导航菜单")
    public Result<List<NavMenuVO>> list() {
        return Result.ok(navMenuService.listAll());
    }

    @PostMapping
    @Operation(summary = "新增导航菜单")
    public Result<NavMenuVO> create(@Valid @RequestBody NavMenuRequest request) {
        return Result.ok(navMenuService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑导航菜单")
    public Result<NavMenuVO> update(@PathVariable Long id, @Valid @RequestBody NavMenuRequest request) {
        return Result.ok(navMenuService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除导航菜单")
    public Result<Void> delete(@PathVariable Long id) {
        navMenuService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "展示 / 隐藏导航菜单")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody NavMenuStatusRequest request) {
        navMenuService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PutMapping("/sort")
    @Operation(summary = "按 ids 顺序重新排序")
    public Result<Void> sort(@Valid @RequestBody NavMenuSortRequest request) {
        navMenuService.sort(request);
        return Result.ok();
    }
}
