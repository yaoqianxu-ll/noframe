package com.noframe.question.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.question.dto.CreateQuestionRequest;
import com.noframe.question.service.QuestionService;
import com.noframe.question.vo.QuestionVO;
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
 * 前台匿名提问箱接口。
 */
@RestController
@RequestMapping("/api/v1/questions")
@RequiredArgsConstructor
@Validated
@Tag(name = "提问箱")
public class QuestionController {

    private final QuestionService questionService;

    @GetMapping
    @Operation(summary = "公开问答列表（仅已通过且有回答）")
    public Result<PageResult<QuestionVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize) {
        return Result.ok(questionService.pagePublic(page, pageSize));
    }

    @PostMapping
    @RateLimit(key = "question:create", limit = 5, windowSeconds = 3600)
    @Operation(summary = "提交提问（匿名或登录，待回答）")
    public Result<Void> create(@Valid @RequestBody CreateQuestionRequest request) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        questionService.create(userId, request);
        return Result.ok();
    }
}
