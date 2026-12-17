package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.ai.dto.AiMemoryRequest;
import com.noframe.ai.service.AiMemoryService;
import com.noframe.ai.vo.AiMemoryVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 访客长期记忆管理接口。
 */
@RestController
@RequestMapping("/api/v1/ai/memories")
@RequiredArgsConstructor
@SaCheckLogin
@Tag(name = "AI 长期记忆")
public class AiMemoryController {

    private final AiMemoryService memoryService;

    @GetMapping
    @Operation(summary = "查看我的长期记忆")
    public Result<List<AiMemoryVO>> list() {
        return Result.ok(memoryService.listForUser(StpUtil.getLoginIdAsLong()));
    }

    @PostMapping
    @RateLimit(key = "ai:memory", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "新增长期记忆")
    public Result<AiMemoryVO> create(@Valid @RequestBody AiMemoryRequest request) {
        return Result.ok(memoryService.create(StpUtil.getLoginIdAsLong(), request));
    }

    @PutMapping("/{id}")
    @RateLimit(key = "ai:memory", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "编辑或启用 / 停用长期记忆")
    public Result<AiMemoryVO> update(@PathVariable Long id,
                                     @Valid @RequestBody AiMemoryRequest request) {
        return Result.ok(memoryService.update(StpUtil.getLoginIdAsLong(), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除长期记忆")
    public Result<Void> delete(@PathVariable Long id) {
        memoryService.delete(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }
}
