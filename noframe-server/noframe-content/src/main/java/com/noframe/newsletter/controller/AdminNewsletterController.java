package com.noframe.newsletter.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.newsletter.service.NewsletterService;
import com.noframe.newsletter.vo.NewsletterSendLogVO;
import com.noframe.newsletter.vo.NewsletterSubscriberVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 后台 Newsletter 管理接口。
 */
@RestController
@RequestMapping("/api/v1/admin/newsletter")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-Newsletter")
public class AdminNewsletterController {

    private final NewsletterService newsletterService;

    @GetMapping("/stats")
    @Operation(summary = "Newsletter 概览")
    public Result<Map<String, Object>> stats() {
        return Result.ok(newsletterService.adminStats());
    }

    @GetMapping("/subscribers")
    @Operation(summary = "订阅者分页")
    public Result<PageResult<NewsletterSubscriberVO>> subscribers(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.ok(newsletterService.pageSubscribers(page, pageSize, keyword, status));
    }

    @DeleteMapping("/subscribers/{id}")
    @Operation(summary = "删除订阅者")
    public Result<Void> deleteSubscriber(@PathVariable Long id) {
        newsletterService.deleteSubscriber(id);
        return Result.ok();
    }

    @GetMapping("/logs")
    @Operation(summary = "发送记录分页")
    public Result<PageResult<NewsletterSendLogVO>> logs(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(newsletterService.pageLogs(page, pageSize));
    }

    @PostMapping("/send")
    @Operation(summary = "立即发送本期周报（经 RabbitMQ 异步投递）")
    public Result<NewsletterSendLogVO> sendNow() {
        return Result.ok(newsletterService.sendWeekly("MANUAL"));
    }

    @PostMapping("/test")
    @Operation(summary = "发送测试周报到指定邮箱")
    public Result<Void> sendTest(@Valid @RequestBody TestRequest request) {
        newsletterService.sendTest(request.getEmail().trim());
        return Result.ok();
    }

    @Data
    public static class TestRequest {
        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        private String email;
    }
}
