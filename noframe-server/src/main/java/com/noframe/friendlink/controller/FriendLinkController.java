package com.noframe.friendlink.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.friendlink.dto.FriendLinkApplyRequest;
import com.noframe.friendlink.service.FriendLinkService;
import com.noframe.friendlink.vo.FriendLinkVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台友链接口。
 */
@RestController
@RequestMapping("/api/v1/friend-links")
@RequiredArgsConstructor
@Validated
@Tag(name = "友链")
public class FriendLinkController {

    private final FriendLinkService friendLinkService;

    @GetMapping
    @Operation(summary = "友链列表（仅审核通过）")
    public Result<List<FriendLinkVO>> list() {
        return Result.ok(friendLinkService.listPublic());
    }

    @PostMapping("/apply")
    @SaCheckLogin
    @RateLimit(key = "friendlink:apply", limit = 5, windowSeconds = 3600, byUser = true)
    @Operation(summary = "申请友链（需审核）")
    public Result<Void> apply(@Valid @RequestBody FriendLinkApplyRequest request) {
        friendLinkService.apply(StpUtil.getLoginIdAsLong(), request);
        return Result.ok();
    }
}
