package com.noframe.statistics.controller;

import com.noframe.common.result.Result;
import com.noframe.statistics.service.PublicStatsService;
import com.noframe.statistics.vo.PublicStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 公开数据面板接口。
 */
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
@Validated
@Tag(name = "公开数据统计")
public class PublicStatsController {

    private final PublicStatsService publicStatsService;

    @GetMapping
    @Operation(summary = "全站公开数据统计")
    public Result<PublicStatsVO> overview() {
        return Result.ok(publicStatsService.overview());
    }

    @GetMapping("/annual/{year}")
    @Operation(summary = "年度写作报告")
    public Result<PublicStatsVO> annual(
            @PathVariable @Min(2000) @Max(2100) Integer year) {
        return Result.ok(publicStatsService.annual(year));
    }
}
