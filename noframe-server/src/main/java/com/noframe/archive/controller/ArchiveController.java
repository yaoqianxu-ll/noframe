package com.noframe.archive.controller;

import com.noframe.archive.service.ArchiveService;
import com.noframe.archive.vo.ArchiveYearVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台文章归档接口。
 * 与 {@code ArticleController} 共用 /api/v1/articles 前缀，/archive 为独立字面量路径，不与既有映射冲突。
 */
@RestController
@RequestMapping("/api/v1/articles")
@RequiredArgsConstructor
@Tag(name = "归档")
public class ArchiveController {

    private final ArchiveService archiveService;

    @GetMapping("/archive")
    @Operation(summary = "文章归档（按年月分组）")
    public Result<List<ArchiveYearVO>> archive() {
        return Result.ok(archiveService.archive());
    }
}
