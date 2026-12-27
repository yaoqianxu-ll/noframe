package com.noframe.note.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.dto.StatusUpdateRequest;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.note.dto.NoteRequest;
import com.noframe.note.service.NoteService;
import com.noframe.note.vo.NoteVO;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台笔记管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/notes")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-笔记管理")
public class AdminNoteController {

    private final NoteService noteService;

    @GetMapping
    @Operation(summary = "笔记分页列表")
    public Result<PageResult<NoteVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {
        return Result.ok(noteService.pageAdmin(page, pageSize, status, categoryId, keyword));
    }

    @GetMapping("/{id}")
    @Operation(summary = "笔记详情")
    public Result<NoteVO> detail(@PathVariable Long id) {
        return Result.ok(noteService.adminDetail(id));
    }

    @PostMapping
    @Operation(summary = "新增笔记")
    public Result<NoteVO> create(@Valid @RequestBody NoteRequest request) {
        return Result.ok(noteService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑笔记")
    public Result<NoteVO> update(@PathVariable Long id, @Valid @RequestBody NoteRequest request) {
        return Result.ok(noteService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除笔记")
    public Result<Void> delete(@PathVariable Long id) {
        noteService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "发布 / 下线笔记")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        noteService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @PostMapping("/links/rebuild")
    @Operation(summary = "重建全部笔记的双向链接关系")
    public Result<Integer> rebuildLinks() {
        return Result.ok(noteService.rebuildAllLinks());
    }
}
