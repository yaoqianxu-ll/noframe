package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.ai.dto.ArticleAssistRequest;
import com.noframe.ai.service.ArticleAssistService;
import com.noframe.ai.vo.ArticleAssistVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台文章 AI 写作辅助：生成摘要、SEO 描述、关键词与标签建议。
 */
@RestController
@RequestMapping("/api/v1/admin/ai")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-AI 写作辅助")
public class AdminArticleAssistController {

    private final ArticleAssistService articleAssistService;

    @PostMapping("/article-assist")
    @RateLimit(key = "admin:article-assist", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "生成文章摘要与标签建议")
    public Result<ArticleAssistVO> articleAssist(@Valid @RequestBody ArticleAssistRequest request) {
        return Result.ok(articleAssistService.assist(request));
    }
}
