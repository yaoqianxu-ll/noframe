package com.noframe.user.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.user.dto.AvatarReviewRequest;
import com.noframe.user.service.UserService;
import com.noframe.user.vo.AvatarReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台头像审核接口。
 */
@RestController
@RequestMapping("/api/v1/admin/avatar-reviews")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-头像审核")
public class AdminAvatarController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "待审核头像列表")
    public Result<PageResult<AvatarReviewVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(userService.pageAvatarReviews(page, pageSize));
    }

    @PatchMapping("/{userId}/review")
    @Operation(summary = "审核头像（1 通过 / 2 拒绝）")
    public Result<Void> review(@PathVariable Long userId,
                               @Valid @RequestBody AvatarReviewRequest request) {
        userService.reviewAvatar(userId, request.getStatus());
        return Result.ok();
    }
}
