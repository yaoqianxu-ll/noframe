package com.noframe.ai.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.ai.service.AiWorkspaceService;
import com.noframe.ai.vo.AiWorkspaceVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 数字分身独立工作台启动接口。
 */
@RestController
@RequestMapping("/api/v1/ai/workspace")
@RequiredArgsConstructor
@Validated
@Tag(name = "AI 数字分身工作台")
public class AiWorkspaceController {

    private final AiWorkspaceService workspaceService;

    @GetMapping
    @Operation(summary = "获取数字人人设、会话历史、消息与长期记忆")
    public Result<AiWorkspaceVO> workspace(
            @RequestParam(required = false) @Positive Long conversationId) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return Result.ok(workspaceService.workspace(userId, conversationId));
    }
}
