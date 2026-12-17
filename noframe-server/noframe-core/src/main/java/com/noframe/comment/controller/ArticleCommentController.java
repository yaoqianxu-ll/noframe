package com.noframe.comment.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.comment.dto.CreateCommentRequest;
import com.noframe.comment.service.CommentService;
import com.noframe.comment.vo.CommentVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台评论接口。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "评论")
public class ArticleCommentController {

    private final CommentService commentService;

    @GetMapping("/articles/{id}/comments")
    @Operation(summary = "获取文章评论树（仅审核通过）")
    public Result<List<CommentVO>> list(@PathVariable Long id) {
        return Result.ok(commentService.listByArticle(id));
    }

    @PostMapping("/comments")
    @SaCheckLogin
    @RateLimit(key = "comment:create", limit = 20, windowSeconds = 60, byUser = true)
    @Operation(summary = "发表评论或回复（需审核）")
    public Result<Void> create(@Valid @RequestBody CreateCommentRequest request) {
        commentService.create(StpUtil.getLoginIdAsLong(), request);
        return Result.ok();
    }
}
