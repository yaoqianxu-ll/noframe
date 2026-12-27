package com.noframe.backup.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.backup.dto.RestoreRequest;
import com.noframe.backup.service.BackupService;
import com.noframe.backup.vo.BackupDrillVO;
import com.noframe.backup.vo.BackupOverviewVO;
import com.noframe.backup.vo.BackupVO;
import com.noframe.backup.vo.RestoreResultVO;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * 后台数据库备份接口：列表、手动备份、下载、删除与恢复。
 */
@RestController
@RequestMapping("/api/v1/admin/backups")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-数据备份")
public class AdminBackupController {

    private final BackupService backupService;

    @GetMapping
    @Operation(summary = "备份概览与文件列表")
    public Result<BackupOverviewVO> overview() {
        return Result.ok(backupService.overview());
    }

    @PostMapping
    @Operation(summary = "立即备份数据库")
    public Result<BackupVO> create() {
        return Result.ok(backupService.create());
    }

    @GetMapping("/{name}/download")
    @Operation(summary = "下载备份文件")
    public ResponseEntity<Resource> download(@PathVariable String name) {
        Path path = backupService.resolveDownload(name);
        FileSystemResource resource = new FileSystemResource(path);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("application/gzip"))
                .contentLength(path.toFile().length())
                .body(resource);
    }

    @DeleteMapping("/{name}")
    @Operation(summary = "删除备份文件")
    public Result<Void> delete(@PathVariable String name) {
        backupService.delete(name);
        return Result.ok();
    }

    @PostMapping("/{name}/restore")
    @Operation(summary = "恢复备份（会先自动生成恢复前快照）")
    public Result<RestoreResultVO> restore(@PathVariable String name,
                                           @Valid @RequestBody RestoreRequest request) {
        return Result.ok(backupService.restore(name, request.getConfirm()));
    }

    @PostMapping("/{name}/drill")
    @Operation(summary = "还原演练：恢复到临时库并校验，不影响生产数据")
    public Result<BackupDrillVO> drill(@PathVariable String name) {
        return Result.ok(backupService.drill(name));
    }

    @PostMapping("/drill-latest")
    @Operation(summary = "演练最新一份备份")
    public Result<BackupDrillVO> drillLatest() {
        return Result.ok(backupService.drillLatest());
    }
}
