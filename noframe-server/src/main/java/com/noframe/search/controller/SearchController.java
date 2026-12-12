package com.noframe.search.controller;

import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.search.service.SearchService;
import com.noframe.search.vo.SearchResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 全站全文检索公开接口。
 */
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@Validated
@Tag(name = "全站检索")
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    @Operation(summary = "全站检索文章 / 笔记 / 作品")
    public Result<PageResult<SearchResultVO>> search(
            @RequestParam @NotBlank(message = "搜索关键词不能为空")
            @Size(max = 50, message = "搜索关键词不能超过 50 个字符") String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") @Min(1) @Max(1000) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize) {
        return Result.ok(searchService.search(keyword, type, page, pageSize));
    }
}
