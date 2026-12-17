package com.noframe.laboratory.controller;

import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.laboratory.service.LabService;
import com.noframe.laboratory.vo.LabDemoVO;
import com.noframe.laboratory.vo.LabVO;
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
 * 实验室公开接口。
 */
@RestController
@RequestMapping("/api/v1/labs")
@RequiredArgsConstructor
@Validated
@Tag(name = "实验室")
public class LabController {

    private final LabService labService;

    @GetMapping
    @Operation(summary = "实验室项目分页列表（仅已发布）")
    public Result<PageResult<LabVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String category) {
        return Result.ok(labService.pagePublic(page, pageSize, category));
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "按 Slug 获取实验室项目详情")
    public Result<LabVO> detail(@PathVariable String slug) {
        return Result.ok(labService.publicDetailBySlug(slug));
    }

    @GetMapping("/slug/{slug}/demo")
    @Operation(summary = "按 Slug 获取可玩化演示配置（仅已发布）")
    public Result<LabDemoVO> demo(@PathVariable String slug) {
        return Result.ok(labService.publicDemoBySlug(slug));
    }
}
