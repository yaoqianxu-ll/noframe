package com.noframe.auth.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.auth.dto.AvatarUploadPolicyRequest;
import com.noframe.auth.service.AuthService;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.file.dto.CompleteUploadRequest;
import com.noframe.file.dto.UploadPolicyRequest;
import com.noframe.file.service.FileService;
import com.noframe.file.vo.FileVO;
import com.noframe.file.vo.UploadPolicyVO;
import com.noframe.user.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 用户头像上传接口：提交后进入管理员审核。
 */
@RestController
@RequestMapping("/api/v1/users/me/avatar")
@RequiredArgsConstructor
@SaCheckLogin
@Tag(name = "用户头像")
public class UserAvatarController {

    private final FileService fileService;
    private final AuthService authService;

    @PostMapping("/upload-policy")
    @RateLimit(key = "avatar:upload-policy", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "申请头像上传凭证")
    public Result<UploadPolicyVO> uploadPolicy(@Valid @RequestBody AvatarUploadPolicyRequest request) {
        UploadPolicyRequest policyRequest = new UploadPolicyRequest();
        policyRequest.setFileName(request.getFileName());
        policyRequest.setFileType(request.getFileType());
        policyRequest.setFileSize(request.getFileSize());
        policyRequest.setCategory("avatar");
        policyRequest.setBusiness("user-avatar");
        UploadPolicyVO policy = fileService.createUploadPolicy(policyRequest, StpUtil.getLoginIdAsLong());
        if ("local".equals(policy.getProvider())) {
            policy.setUploadUrl("/api/v1/users/me/avatar/local-upload");
        }
        return Result.ok(policy);
    }

    @PostMapping("/local-upload")
    @RateLimit(key = "avatar:local-upload", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "本地存储模式上传头像")
    public Result<Map<String, String>> localUpload(@RequestParam("ticket") String ticket,
                                                   @RequestPart("file") MultipartFile file) {
        return Result.ok(fileService.uploadLocal(ticket, file, StpUtil.getLoginIdAsLong()));
    }

    @PostMapping("/complete")
    @RateLimit(key = "avatar:complete", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "头像上传完成，提交管理员审核")
    public Result<UserVO> complete(@Valid @RequestBody CompleteUploadRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        FileVO file = fileService.completeUpload(request.getTicket(), userId);
        if (!"avatar".equals(file.getCategory())) {
            throw new BusinessException("文件分类不正确");
        }
        return Result.ok(authService.submitAvatar(userId, file.getUrl()));
    }
}
