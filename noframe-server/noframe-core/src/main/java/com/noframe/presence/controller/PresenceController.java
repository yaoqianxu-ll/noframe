package com.noframe.presence.controller;

import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.presence.dto.PresenceHeartbeatRequest;
import com.noframe.presence.service.PresenceService;
import com.noframe.presence.vo.PresenceSummaryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 此刻在线接口：匿名访客可用的心跳上报与在线摘要。
 */
@RestController
@RequestMapping("/api/v1/presence")
@RequiredArgsConstructor
@Tag(name = "此刻在线", description = "在线人数与正在读的文章")
public class PresenceController {

    private final PresenceService presenceService;

    @PostMapping("/heartbeat")
    @RateLimit(key = "presence:heartbeat", limit = 120, windowSeconds = 60)
    @Operation(summary = "在线心跳上报")
    public Result<Void> heartbeat(@Valid @RequestBody PresenceHeartbeatRequest request) {
        presenceService.heartbeat(request);
        return Result.ok();
    }

    @GetMapping("/summary")
    @Operation(summary = "获取此刻在线摘要")
    public Result<PresenceSummaryVO> summary() {
        return Result.ok(presenceService.summary());
    }
}
