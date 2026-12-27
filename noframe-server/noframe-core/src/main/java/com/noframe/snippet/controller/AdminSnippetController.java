package com.noframe.snippet.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.snippet.dto.SnippetRequest;
import com.noframe.snippet.service.SnippetService;
import com.noframe.snippet.vo.SnippetVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台代码片段管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/snippets")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-代码片段")
public class AdminSnippetController {

    private final SnippetService snippetService;

    @GetMapping
    @Operation(summary = "代码片段分页列表")
    public Result<PageResult<SnippetVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String keyword) {
        return Result.ok(snippetService.pageAdmin(page, pageSize, language, keyword));
    }

    @PostMapping
    @Operation(summary = "新增代码片段")
    public Result<SnippetVO> create(@Valid @RequestBody SnippetRequest request) {
        return Result.ok(snippetService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑代码片段")
    public Result<SnippetVO> update(@PathVariable Long id, @Valid @RequestBody SnippetRequest request) {
        return Result.ok(snippetService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除代码片段")
    public Result<Void> delete(@PathVariable Long id) {
        snippetService.delete(id);
        return Result.ok();
    }
}
