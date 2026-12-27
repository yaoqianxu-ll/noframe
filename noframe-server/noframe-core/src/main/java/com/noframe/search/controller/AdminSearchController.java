package com.noframe.search.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.Result;
import com.noframe.common.result.ResultCode;
import com.noframe.search.service.SearchIndexService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台全站检索维护接口。
 */
@RestController
@RequestMapping("/api/v1/admin/search")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-全站检索")
public class AdminSearchController {

    private final SearchIndexService searchIndexService;

    @PostMapping("/rebuild")
    @Operation(summary = "全量重建全文检索索引")
    public Result<Integer> rebuild() {
        int count = searchIndexService.rebuildAll();
        if (count < 0) {
            return Result.fail(ResultCode.BAD_REQUEST, "全文检索未启用，请先配置 Easy-Es 与 Elasticsearch");
        }
        return Result.ok("索引重建完成", count);
    }
}
