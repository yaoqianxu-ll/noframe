package com.noframe.site.controller;

import com.noframe.common.result.Result;
import com.noframe.file.service.ImageOptimizationService;
import com.noframe.file.service.ImageOptimizationService.ImageConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台图片优化配置接口。
 */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
@Tag(name = "站点", description = "站点配置、Footer 与 Banner 公开接口")
public class SiteImageConfigController {

    private final ImageOptimizationService imageOptimizationService;

    @GetMapping("/image-config")
    @Operation(summary = "获取图片优化配置（响应式 srcset 使用）")
    public Result<ImageConfigVO> imageConfig() {
        return Result.ok(imageOptimizationService.publicConfig());
    }
}
