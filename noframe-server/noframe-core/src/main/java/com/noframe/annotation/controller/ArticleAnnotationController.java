package com.noframe.annotation.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.annotation.dto.AnnotationNoteRequest;
import com.noframe.annotation.dto.AnnotationRequest;
import com.noframe.annotation.service.ArticleAnnotationService;
import com.noframe.annotation.vo.AnnotationVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 文章划线批注接口：仅登录用户可读写自己的批注。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "划线批注")
public class ArticleAnnotationController {

    private final ArticleAnnotationService annotationService;

    @GetMapping("/articles/{articleId}/annotations")
    @SaCheckLogin
    @Operation(summary = "当前用户在某篇文章下的批注列表")
    public Result<List<AnnotationVO>> list(@PathVariable Long articleId) {
        return Result.ok(annotationService.listByArticle(StpUtil.getLoginIdAsLong(), articleId));
    }

    @PostMapping("/articles/{articleId}/annotations")
    @SaCheckLogin
    @RateLimit(key = "annotation:create", limit = 30, windowSeconds = 60, byUser = true)
    @Operation(summary = "新建划线批注")
    public Result<AnnotationVO> create(@PathVariable Long articleId,
                                       @Valid @RequestBody AnnotationRequest request) {
        return Result.ok(annotationService.create(StpUtil.getLoginIdAsLong(), articleId, request));
    }

    @PutMapping("/annotations/{id}")
    @SaCheckLogin
    @Operation(summary = "修改批注内容")
    public Result<AnnotationVO> updateNote(@PathVariable Long id,
                                           @Valid @RequestBody AnnotationNoteRequest request) {
        return Result.ok(annotationService.updateNote(StpUtil.getLoginIdAsLong(), id, request));
    }

    @DeleteMapping("/annotations/{id}")
    @SaCheckLogin
    @Operation(summary = "删除批注")
    public Result<Void> delete(@PathVariable Long id) {
        annotationService.delete(StpUtil.getLoginIdAsLong(), id);
        return Result.ok();
    }
}
