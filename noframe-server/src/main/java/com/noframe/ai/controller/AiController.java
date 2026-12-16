package com.noframe.ai.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.ai.dto.AiAskRequest;
import com.noframe.ai.service.AiChatService;
import com.noframe.ai.service.AiIndexService;
import com.noframe.ai.service.AiSearchService;
import com.noframe.ai.vo.AiSearchResultVO;
import com.noframe.ai.vo.AiStatusVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.common.util.IpUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * 前台语义检索与站内 AI 问答。
 */
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Validated
@Tag(name = "AI 语义检索与问答")
public class AiController {

    private final AiIndexService aiIndexService;
    private final AiSearchService aiSearchService;
    private final AiChatService aiChatService;

    @GetMapping("/status")
    @Operation(summary = "AI 功能可用状态")
    public Result<AiStatusVO> status() {
        return Result.ok(aiIndexService.status(false));
    }

    @GetMapping("/search")
    @RateLimit(key = "ai:search", limit = 30, windowSeconds = 60)
    @Operation(summary = "语义检索")
    public Result<List<AiSearchResultVO>> search(
            @RequestParam @NotBlank @Size(max = 200) String query,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "8") @Min(1) @Max(10) int limit) {
        return Result.ok(aiSearchService.search(query, type, limit));
    }

    @PostMapping(value = "/ask", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @RateLimit(key = "ai:ask", limit = 5, windowSeconds = 60, byUser = true,
            message = "AI 问答请求过于频繁，请稍后再试")
    @Operation(summary = "站内 RAG 问答（SSE 流式返回）")
    public SseEmitter ask(@Valid @RequestBody AiAskRequest request,
                          HttpServletRequest servletRequest) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        return aiChatService.ask(request.getQuestion(), request.getHistory(),
                request.getConversationId(), userId, request.getMetadata(),
                request.getThinking(), IpUtils.getClientIp(servletRequest));
    }
}
