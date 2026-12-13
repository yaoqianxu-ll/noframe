package com.noframe.file.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.file.dto.CompleteUploadRequest;
import com.noframe.file.dto.UploadPolicyRequest;
import com.noframe.file.service.FileService;
import com.noframe.file.vo.FileVO;
import com.noframe.file.vo.UploadPolicyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.Set;

/**
 * 用户端通用文件上传接口。
 */
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "文件上传")
public class UserFileController {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of("article", "chat", "avatar");

    private final FileService fileService;

    @PostMapping("/upload-policy")
    @RateLimit(key = "file:upload-policy", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "申请上传凭证")
    public Result<UploadPolicyVO> uploadPolicy(@Valid @RequestBody UploadPolicyRequest request) {
        if (!ALLOWED_CATEGORIES.contains(request.getCategory())) {
            throw new BusinessException("该文件分类不允许普通用户上传");
        }
        return Result.ok(fileService.createUploadPolicy(request, StpUtil.getLoginIdAsLong(),
                "/api/v1/files/local-upload"));
    }

    @PostMapping("/local-upload")
    @RateLimit(key = "file:local-upload", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "本地存储模式上传文件")
    public Result<Map<String, String>> localUpload(@RequestParam("ticket") String ticket,
                                                   @RequestPart("file") MultipartFile file) {
        return Result.ok(fileService.uploadLocal(ticket, file, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/complete")
    @RateLimit(key = "file:complete", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "上传完成，保存文件记录")
    public Result<FileVO> complete(@Valid @RequestBody CompleteUploadRequest request) {
        return Result.ok(fileService.completeUpload(request.getTicket(), StpUtil.getLoginIdAsLong()));
    }
}
