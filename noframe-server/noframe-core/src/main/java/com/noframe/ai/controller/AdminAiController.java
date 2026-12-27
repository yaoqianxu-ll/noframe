package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.ai.service.AiIndexService;
import com.noframe.ai.vo.AiStatusVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台 AI 索引管理。
 */
@RestController
@RequestMapping("/api/v1/admin/ai")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-AI 索引管理")
public class AdminAiController {

    private final AiIndexService aiIndexService;

    @GetMapping("/status")
    @Operation(summary = "语义索引状态")
    public Result<AiStatusVO> status() {
        return Result.ok(aiIndexService.status(true));
    }

    @PostMapping("/reindex")
    @Operation(summary = "异步重建语义索引")
    public Result<String> reindex() {
        aiIndexService.rebuildAsync();
        return Result.ok("已开始重建语义索引");
    }
}
