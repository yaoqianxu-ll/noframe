package com.noframe.menu.controller;

import com.noframe.common.result.Result;
import com.noframe.menu.service.NavMenuService;
import com.noframe.menu.vo.NavMenuVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台导航菜单接口。
 */
@RestController
@RequestMapping("/api/v1/site/nav-menus")
@RequiredArgsConstructor
@Tag(name = "站点")
public class NavMenuController {

    private final NavMenuService navMenuService;

    @GetMapping
    @Operation(summary = "获取启用的前台导航菜单")
    public Result<List<NavMenuVO>> list() {
        return Result.ok(navMenuService.listPublic());
    }
}
