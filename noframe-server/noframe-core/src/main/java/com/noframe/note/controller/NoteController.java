package com.noframe.note.controller;

import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.note.service.NoteService;
import com.noframe.note.vo.NoteGraphVO;
import com.noframe.note.vo.NoteLinksVO;
import com.noframe.note.vo.NoteVO;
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

/**
 * 笔记公开接口。
 */
@RestController
@RequestMapping("/api/v1/notes")
@RequiredArgsConstructor
@Validated
@Tag(name = "笔记")
public class NoteController {

    private final NoteService noteService;

    @GetMapping
    @Operation(summary = "笔记分页列表（仅已发布）")
    public Result<PageResult<NoteVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(noteService.pagePublic(page, pageSize, categoryId, keyword));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "按 Slug 获取笔记详情")
    public Result<NoteVO> detail(@PathVariable String slug) {
        return Result.ok(noteService.publicDetailBySlug(slug));
    }

    @GetMapping("/slug/{slug}/links")
    @Operation(summary = "获取笔记的出链、反链与未解析链接")
    public Result<NoteLinksVO> links(@PathVariable String slug) {
        return Result.ok(noteService.publicLinksBySlug(slug));
    }

    @GetMapping("/graph")
    @Operation(summary = "获取已发布笔记的知识图谱")
    public Result<NoteGraphVO> graph(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long tagId) {
        return Result.ok(noteService.publicGraph(categoryId, tagId));
    }
}
