package com.noframe.guestbook.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.guestbook.dto.CreateGuestbookRequest;
import com.noframe.guestbook.service.GuestbookService;
import com.noframe.guestbook.vo.GuestbookVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台留言板接口。
 */
@RestController
@RequestMapping("/api/v1/guestbook")
@RequiredArgsConstructor
@Validated
@Tag(name = "留言板")
public class GuestbookController {

    private final GuestbookService guestbookService;

    @GetMapping
    @Operation(summary = "留言列表（仅审核通过）")
    public Result<PageResult<GuestbookVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize) {
        return Result.ok(guestbookService.pagePublic(page, pageSize));
    }

    @PostMapping
    @SaCheckLogin
    @RateLimit(key = "guestbook:create", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "发表留言（需审核）")
    public Result<Void> create(@Valid @RequestBody CreateGuestbookRequest request) {
        guestbookService.create(StpUtil.getLoginIdAsLong(), request);
        return Result.ok();
    }
}
