package com.noframe.file.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.file.dto.CompleteUploadRequest;
import com.noframe.file.dto.UploadPolicyRequest;
import com.noframe.file.service.FileService;
import com.noframe.file.vo.FileVO;
import com.noframe.file.vo.UploadPolicyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 后台文件管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/files")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-文件管理")
public class AdminFileController {

    private final FileService fileService;

    @PostMapping("/upload-policy")
    @Operation(summary = "申请文件上传凭证")
    public Result<UploadPolicyVO> uploadPolicy(@Valid @RequestBody UploadPolicyRequest request) {
        return Result.ok(fileService.createUploadPolicy(request, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/local-upload")
    @Operation(summary = "本地存储模式上传文件（开发环境）")
    public Result<Map<String, String>> localUpload(@RequestParam("ticket") String ticket,
                                                   @RequestPart("file") MultipartFile file) {
        return Result.ok(fileService.uploadLocal(ticket, file, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/complete")
    @Operation(summary = "上传完成，保存文件记录")
    public Result<FileVO> complete(@Valid @RequestBody CompleteUploadRequest request) {
        return Result.ok(fileService.completeUpload(request.getTicket(), StpUtil.getLoginIdAsLong()));
    }

    @GetMapping
    @Operation(summary = "文件分页列表")
    public Result<PageResult<FileVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String business,
            @RequestParam(required = false) String keyword) {
        return Result.ok(fileService.pageFiles(page, pageSize, category, business, keyword));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除文件（先检查引用）")
    public Result<Void> delete(@PathVariable Long id) {
        fileService.deleteFile(id);
        return Result.ok();
    }
}
