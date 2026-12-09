package com.noframe.project.controller;

import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.project.service.ProjectService;
import com.noframe.project.vo.ProjectVO;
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
 * 作品公开接口。
 */
@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Validated
@Tag(name = "作品")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @Operation(summary = "作品分页列表（仅已发布）")
    public Result<PageResult<ProjectVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Boolean featured) {
        return Result.ok(projectService.pagePublic(page, pageSize, featured));
    }

    @GetMapping("/featured")
    @Operation(summary = "精选作品列表")
    public Result<List<ProjectVO>> featured() {
        return Result.ok(projectService.featured());
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "按 Slug 获取作品详情")
    public Result<ProjectVO> detail(@PathVariable String slug) {
        return Result.ok(projectService.publicDetailBySlug(slug));
    }
}
