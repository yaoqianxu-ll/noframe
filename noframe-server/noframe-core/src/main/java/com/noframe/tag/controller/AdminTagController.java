package com.noframe.tag.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.tag.dto.TagRequest;
import com.noframe.tag.service.TagService;
import com.noframe.tag.vo.TagVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台标签管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/tags")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-标签管理")
public class AdminTagController {

    private final TagService tagService;

    @GetMapping
    @Operation(summary = "标签列表")
    public Result<List<TagVO>> list() {
        return Result.ok(tagService.listAll());
    }

    @PostMapping
    @Operation(summary = "新增标签")
    public Result<TagVO> create(@Valid @RequestBody TagRequest request) {
        return Result.ok(tagService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑标签")
    public Result<TagVO> update(@PathVariable Long id, @Valid @RequestBody TagRequest request) {
        return Result.ok(tagService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除标签")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.ok();
    }
}
