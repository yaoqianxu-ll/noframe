package com.noframe.ai.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.ai.service.AiSkillService;
import com.noframe.ai.vo.AiSkillShortcutVO;
import com.noframe.ai.vo.AiSkillVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * AI 技能目录：系统技能只读，个人技能按登录用户隔离。
 */
@RestController
@RequestMapping("/api/v1/ai/skills")
@RequiredArgsConstructor
@Validated
@Tag(name = "AI 技能")
public class AiSkillController {

    private final AiSkillService skillService;

    @GetMapping
    @Operation(summary = "查看系统技能与我的个人技能")
    public Result<List<AiSkillVO>> list() {
        return Result.ok(skillService.list(currentUserId()));
    }

    @GetMapping("/shortcuts")
    @Operation(summary = "按斜杠命令检索技能快捷提示")
    public Result<List<AiSkillShortcutVO>> shortcuts(
            @RequestParam(required = false) @Size(max = 64, message = "技能检索词过长") String query,
            @RequestParam(defaultValue = "10") @Min(1) @Max(20) int limit) {
        return Result.ok(skillService.shortcuts(currentUserId(), query, limit));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @SaCheckLogin
    @RateLimit(key = "ai:skill:install", limit = 10, windowSeconds = 60, byUser = true,
            message = "技能安装过于频繁，请稍后再试")
    @Operation(summary = "上传并安装个人技能（支持 SKILL.md 或 ZIP）")
    public Result<AiSkillVO> install(@RequestPart("file") MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            return Result.ok(skillService.install(
                    StpUtil.getLoginIdAsLong(),
                    file.getOriginalFilename(),
                    input,
                    file.getSize()
            ));
        } catch (IOException exception) {
            throw new BusinessException("技能包读取失败");
        }
    }

    @DeleteMapping("/{skillName}")
    @SaCheckLogin
    @RateLimit(key = "ai:skill:delete", limit = 30, windowSeconds = 60, byUser = true,
            message = "技能删除过于频繁，请稍后再试")
    @Operation(summary = "删除我的个人技能")
    public Result<Void> delete(
            @PathVariable @Pattern(
                    regexp = "[a-z0-9][a-z0-9_-]{0,63}",
                    message = "技能名称格式不正确"
            ) String skillName) {
        skillService.delete(StpUtil.getLoginIdAsLong(), skillName);
        return Result.ok();
    }

    private Long currentUserId() {
        return StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
    }
}
