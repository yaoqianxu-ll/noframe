package com.noframe.digest.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.digest.dto.DigestSettingsRequest;
import com.noframe.digest.service.DailyDigestService;
import com.noframe.digest.service.DigestSettingsService;
import com.noframe.digest.service.DigestSettingsService.DigestSettings;
import com.noframe.digest.vo.DailyDigestDetailVO;
import com.noframe.digest.vo.DailyDigestVO;
import com.noframe.digest.vo.DigestSettingsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * 后台站长日报接口：历史列表、详情预览、立即生成与调度设置。
 */
@RestController
@RequestMapping("/api/v1/admin/digests")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-站长日报")
public class AdminDigestController {

    private final DailyDigestService dailyDigestService;
    private final DigestSettingsService digestSettingsService;

    @GetMapping
    @Operation(summary = "站长日报分页列表")
    public Result<PageResult<DailyDigestVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.ok(dailyDigestService.page(page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "站长日报详情（含 HTML 正文）")
    public Result<DailyDigestDetailVO> detail(@PathVariable Long id) {
        return Result.ok(dailyDigestService.detail(id));
    }

    @PostMapping("/generate")
    @Operation(summary = "立即生成站长日报（默认今天）")
    public Result<DailyDigestDetailVO> generate(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return Result.ok(dailyDigestService.generate(date));
    }

    @GetMapping("/settings")
    @Operation(summary = "读取日报调度设置")
    public Result<DigestSettingsVO> settings() {
        return Result.ok(toSettingsVO(digestSettingsService.settings()));
    }

    @PutMapping("/settings")
    @Operation(summary = "修改日报调度设置")
    public Result<DigestSettingsVO> updateSettings(@Valid @RequestBody DigestSettingsRequest request) {
        DigestSettings updated = digestSettingsService.update(Boolean.TRUE.equals(request.getEnabled()),
                request.getTime());
        return Result.ok(toSettingsVO(updated));
    }

    private DigestSettingsVO toSettingsVO(DigestSettings settings) {
        DigestSettingsVO vo = new DigestSettingsVO();
        vo.setEnabled(settings.enabled());
        vo.setTime(settings.time());
        return vo;
    }
}
