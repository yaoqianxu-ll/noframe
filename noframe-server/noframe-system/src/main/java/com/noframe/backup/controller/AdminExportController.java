package com.noframe.backup.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.backup.service.DataExportService;
import com.noframe.backup.vo.ExportDatasetVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 后台业务数据导出接口。
 */
@RestController
@RequestMapping("/api/v1/admin/exports")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-数据导出")
public class AdminExportController {

    private final DataExportService dataExportService;

    @GetMapping
    @Operation(summary = "可导出的数据集列表")
    public Result<List<ExportDatasetVO>> datasets() {
        return Result.ok(dataExportService.datasets());
    }

    @GetMapping("/{dataset}")
    @Operation(summary = "导出数据集（CSV / JSON）")
    public void export(@PathVariable String dataset,
                       @RequestParam(defaultValue = "csv") String format,
                       HttpServletResponse response) throws IOException {
        String filename = dataExportService.prepare(dataset, format);
        boolean json = filename.endsWith(".json");
        response.setContentType(json ? "application/json;charset=UTF-8" : "text/csv;charset=UTF-8");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(filename, StandardCharsets.UTF_8).build().toString());
        dataExportService.export(dataset, format, response.getOutputStream());
    }
}
