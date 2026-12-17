package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.ai.dto.AiConversationDistillRequest;
import com.noframe.ai.dto.AiConversationUpdateRequest;
import com.noframe.ai.service.AiConversationService;
import com.noframe.ai.vo.AiConversationDetailVO;
import com.noframe.ai.vo.AiConversationVO;
import com.noframe.ai.vo.AiDistillResultVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 会话历史与对话沉淀接口。
 */
@RestController
@RequestMapping("/api/v1/ai/conversations")
@RequiredArgsConstructor
@SaCheckLogin
@Tag(name = "AI 会话历史")
public class AiConversationController {

    private final AiConversationService conversationService;

    @GetMapping
    @Operation(summary = "当前用户的 AI 会话列表")
    public Result<List<AiConversationVO>> list() {
        return Result.ok(conversationService.list(StpUtil.getLoginIdAsLong()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "AI 会话详情与消息")
    public Result<AiConversationDetailVO> detail(@PathVariable Long id) {
        return Result.ok(conversationService.detail(StpUtil.getLoginIdAsLong(), id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "重命名 AI 会话")
    public Result<AiConversationVO> rename(@PathVariable Long id,
                                           @Valid @RequestBody AiConversationUpdateRequest request) {
        return Result.ok(conversationService.rename(StpUtil.getLoginIdAsLong(), id, request.getTitle()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除 AI 会话")
    public Result<Void> delete(@PathVariable Long id) {
        conversationService.delete(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/distill")
    @RateLimit(key = "ai:distill", limit = 10, windowSeconds = 60, byUser = true,
            message = "整理草稿过于频繁，请稍后再试")
    @Operation(summary = "把会话沉淀为笔记或文章草稿")
    public Result<AiDistillResultVO> distill(@PathVariable Long id,
                                             @Valid @RequestBody AiConversationDistillRequest request) {
        return Result.ok(conversationService.distill(StpUtil.getLoginIdAsLong(), id, request));
    }
}
