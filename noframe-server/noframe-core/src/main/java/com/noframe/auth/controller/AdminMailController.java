package com.noframe.auth.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.auth.dto.MailTestRequest;
import com.noframe.auth.service.EmailSender;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台邮件配置接口。
 */
@RestController
@RequestMapping("/api/v1/admin/mail")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-邮件配置")
public class AdminMailController {

    private final EmailSender emailSender;

    @PostMapping("/test")
    @Operation(summary = "发送测试邮件")
    public Result<Void> test(@Valid @RequestBody MailTestRequest request) {
        emailSender.sendTest(request.getEmail());
        return Result.ok();
    }
}
