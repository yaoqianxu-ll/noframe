package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.noframe.ai.dto.ArticleReviewRequest;
import com.noframe.ai.service.ArticleAssistService;
import com.noframe.ai.vo.ArticleReviewVO;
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
 * 创作中心文章级 AI 审稿：发布前检查错别字、标题、SEO 与可读性。
 */
@RestController
@RequestMapping("/api/v1/studio/ai")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "创作中心-AI 审稿")
public class StudioArticleReviewController {

    private final ArticleAssistService articleAssistService;

    @PostMapping("/article-review")
    @RateLimit(key = "studio:article-review", limit = 10, windowSeconds = 60, byUser = true)
    @Operation(summary = "文章级 AI 审稿", description = "从错别字、标题、SEO、可读性四方面审查，返回总分、维度分与修改建议")
    public Result<ArticleReviewVO> articleReview(@Valid @RequestBody ArticleReviewRequest request) {
        return Result.ok(articleAssistService.review(request));
    }
}
