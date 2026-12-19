package com.noframe.inspiration.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.inspiration.dto.InspirationConvertRequest;
import com.noframe.inspiration.dto.InspirationCreateRequest;
import com.noframe.inspiration.dto.InspirationUpdateRequest;
import com.noframe.inspiration.service.InspirationService;
import com.noframe.inspiration.vo.InspirationOutlineVO;
import com.noframe.inspiration.vo.InspirationVO;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 灵感收集箱接口：按当前登录用户隔离数据。
 */
@RestController
@RequestMapping("/api/v1/inspirations")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "灵感收集箱")
public class InspirationController {

    private final InspirationService inspirationService;

    @GetMapping
    @Operation(summary = "灵感分页列表")
    public Result<PageResult<InspirationVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword) {
        return Result.ok(inspirationService.page(StpUtil.getLoginIdAsLong(), page, pageSize,
                status, type, keyword));
    }

    @GetMapping("/{id}")
    @Operation(summary = "灵感详情")
    public Result<InspirationVO> detail(@PathVariable Long id) {
        return Result.ok(inspirationService.detail(StpUtil.getLoginIdAsLong(), id));
    }

    @PostMapping
    @Operation(summary = "创建灵感")
    public Result<InspirationVO> create(@Valid @RequestBody InspirationCreateRequest request) {
        return Result.ok(inspirationService.create(StpUtil.getLoginIdAsLong(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑灵感")
    public Result<InspirationVO> update(@PathVariable Long id,
                                        @Valid @RequestBody InspirationUpdateRequest request) {
        return Result.ok(inspirationService.update(StpUtil.getLoginIdAsLong(), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除灵感")
    public Result<Void> delete(@PathVariable Long id) {
        inspirationService.delete(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }

    @PostMapping("/{id}/outline")
    @Operation(summary = "AI 生成写作提纲")
    public Result<InspirationOutlineVO> outline(@PathVariable Long id) {
        return Result.ok(inspirationService.generateOutline(StpUtil.getLoginIdAsLong(), id));
    }

    @PostMapping("/{id}/convert")
    @Operation(summary = "标记灵感已转为文章")
    public Result<InspirationVO> convert(@PathVariable Long id,
                                         @RequestBody(required = false) InspirationConvertRequest request) {
        Long articleId = request == null ? null : request.getArticleId();
        return Result.ok(inspirationService.convert(StpUtil.getLoginIdAsLong(), id, articleId));
    }
}
