package com.noframe.series.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.series.dto.SeriesRequest;
import com.noframe.series.service.SeriesService;
import com.noframe.series.vo.SeriesVO;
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
 * 后台专栏管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/series")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-专栏管理")
public class AdminSeriesController {

    private final SeriesService seriesService;

    @GetMapping
    @Operation(summary = "专栏列表")
    public Result<List<SeriesVO>> list() {
        return Result.ok(seriesService.listAdmin());
    }

    @PostMapping
    @Operation(summary = "新建专栏")
    public Result<SeriesVO> create(@Valid @RequestBody SeriesRequest request) {
        return Result.ok(seriesService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑专栏")
    public Result<SeriesVO> update(@PathVariable Long id, @Valid @RequestBody SeriesRequest request) {
        return Result.ok(seriesService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除专栏")
    public Result<Void> delete(@PathVariable Long id) {
        seriesService.delete(id);
        return Result.ok();
    }
}
