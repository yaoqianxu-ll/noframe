package com.noframe.question.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.question.dto.AnswerQuestionRequest;
import com.noframe.question.dto.QuestionStatusRequest;
import com.noframe.question.service.QuestionService;
import com.noframe.question.vo.AdminQuestionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台提问箱管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/questions")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-提问箱")
public class AdminQuestionController {

    private final QuestionService questionService;

    @GetMapping
    @Operation(summary = "提问分页列表")
    public Result<PageResult<AdminQuestionVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(questionService.pageAdmin(page, pageSize, status, keyword));
    }

    @PutMapping("/{id}/answer")
    @Operation(summary = "站长回答（回答即通过公开）")
    public Result<Void> answer(@PathVariable Long id, @Valid @RequestBody AnswerQuestionRequest request) {
        questionService.answer(id, StpUtil.getLoginIdAsLong(), request.getContent());
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "审核提问（通过 / 拒绝）")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody QuestionStatusRequest request) {
        questionService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除提问")
    public Result<Void> delete(@PathVariable Long id) {
        questionService.delete(id);
        return Result.ok();
    }
}
