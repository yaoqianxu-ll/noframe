package com.noframe.series.controller;

import com.noframe.common.result.Result;
import com.noframe.series.service.SeriesService;
import com.noframe.series.vo.SeriesDetailVO;
import com.noframe.series.vo.SeriesVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 专栏公开接口。
 */
@RestController
@RequestMapping("/api/v1/series")
@RequiredArgsConstructor
@Validated
@Tag(name = "专栏")
public class SeriesController {

    private final SeriesService seriesService;

    @GetMapping
    @Operation(summary = "专栏列表（仅展示中的专栏）")
    public Result<List<SeriesVO>> list() {
        return Result.ok(seriesService.listPublic());
    }

    @GetMapping("/{slug}")
    @Operation(summary = "按 Slug 获取专栏详情")
    public Result<SeriesDetailVO> detail(@PathVariable String slug) {
        return Result.ok(seriesService.detailBySlug(slug));
    }
}
