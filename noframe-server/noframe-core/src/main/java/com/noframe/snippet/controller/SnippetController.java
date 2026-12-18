package com.noframe.snippet.controller;

import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.snippet.service.SnippetService;
import com.noframe.snippet.vo.SnippetVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 代码片段公开接口（无需登录）。
 */
@RestController
@RequestMapping("/api/v1/snippets")
@RequiredArgsConstructor
@Validated
@Tag(name = "代码片段")
public class SnippetController {

    private final SnippetService snippetService;

    @GetMapping
    @Operation(summary = "代码片段分页列表（仅公开）")
    public Result<PageResult<SnippetVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) long pageSize,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String keyword) {
        return Result.ok(snippetService.pagePublic(page, pageSize, language, keyword));
    }

    @GetMapping("/languages")
    @Operation(summary = "公开代码片段语言列表")
    public Result<List<String>> languages() {
        return Result.ok(snippetService.listPublicLanguages());
    }

    @GetMapping("/{id}")
    @Operation(summary = "公开代码片段详情")
    public Result<SnippetVO> detail(@PathVariable Long id) {
        return Result.ok(snippetService.publicDetail(id));
    }
}
