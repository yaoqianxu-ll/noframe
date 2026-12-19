package com.noframe.transfer.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.Result;
import com.noframe.transfer.service.ContentTransferService;
import com.noframe.transfer.vo.ExportArchiveVO;
import com.noframe.transfer.vo.ImportResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 创作中心-内容导入导出。
 *
 * <p>导出返回 ZIP 二进制流；导入解析 Obsidian 仓库压缩包并创建草稿。</p>
 */
@RestController
@RequestMapping("/api/v1/studio/content")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "创作中心-内容导入导出")
public class ContentTransferController {

    private static final MediaType APPLICATION_ZIP = MediaType.parseMediaType("application/zip");

    private final ContentTransferService contentTransferService;

    @GetMapping("/export")
    @Operation(summary = "导出内容为 ZIP（普通用户导出本人文章，管理员导出全站文章与全部笔记）")
    public ResponseEntity<byte[]> export() {
        ExportArchiveVO archive = contentTransferService.export(StpUtil.getLoginIdAsLong(), isAdmin());
        byte[] content = archive.getContent() == null ? new byte[0] : archive.getContent();
        return ResponseEntity.ok()
                .contentType(APPLICATION_ZIP)
                .cacheControl(CacheControl.noStore())
                .contentLength(content.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + archive.getFileName() + "\"")
                .body(content);
    }

    @PostMapping(value = "/import/obsidian", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "导入 Obsidian 仓库 ZIP（解析 Markdown 创建草稿文章 / 笔记）")
    public Result<ImportResultVO> importObsidian(
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false, defaultValue = ContentTransferService.TARGET_ARTICLE)
            @Pattern(regexp = "(?i)^(ARTICLE|NOTE)$", message = "导入目标只能是 ARTICLE 或 NOTE") String target) {
        return Result.ok(contentTransferService.importObsidian(file, target,
                StpUtil.getLoginIdAsLong(), isAdmin()));
    }

    private boolean isAdmin() {
        return StpUtil.hasRole("ADMIN") || StpUtil.hasRole("SUPER_ADMIN");
    }
}
