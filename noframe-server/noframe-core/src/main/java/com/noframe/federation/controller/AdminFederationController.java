package com.noframe.federation.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.federation.service.FederationAdminService;
import com.noframe.federation.vo.AdminFollowerVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台 ActivityPub 关注者管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/federation")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-ActivityPub 管理")
public class AdminFederationController {

    private final FederationAdminService federationAdminService;

    @GetMapping("/followers")
    @Operation(summary = "ActivityPub 关注者列表")
    public Result<List<AdminFollowerVO>> followers() {
        return Result.ok(federationAdminService.listFollowers());
    }

    @DeleteMapping("/followers/{id}")
    @Operation(summary = "移除 ActivityPub 关注者")
    public Result<Void> delete(@PathVariable Long id) {
        federationAdminService.deleteFollower(id);
        return Result.ok();
    }
}
