package com.noframe.user.controller;

import com.noframe.common.result.Result;
import com.noframe.user.service.UserProfileService;
import com.noframe.user.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开名片接口（无需登录）。
 */
@RestController
@RequestMapping("/api/v1/cards")
@RequiredArgsConstructor
@Tag(name = "公开名片")
public class PublicCardController {

    private final UserProfileService userProfileService;

    @GetMapping("/{userId}")
    @Operation(summary = "获取用户公开名片")
    public Result<UserProfileVO> card(@PathVariable Long userId) {
        return Result.ok(userProfileService.getPublicCard(userId));
    }
}
