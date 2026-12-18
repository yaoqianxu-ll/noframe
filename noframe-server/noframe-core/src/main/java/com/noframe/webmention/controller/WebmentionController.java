package com.noframe.webmention.controller;

import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.webmention.service.WebmentionService;
import com.noframe.webmention.vo.WebmentionVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Webmention 公开接口：接收外部站点的提及（表单提交），以及文章页展示已验证的提及列表。
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Webmention")
public class WebmentionController {

    private final WebmentionService webmentionService;

    /**
     * 接收 Webmention：source 必须真实链接到 target，验证通过后展示。
     */
    @PostMapping("/webmention")
    @RateLimit(key = "webmention:receive", limit = 20, windowSeconds = 3600)
    @Operation(summary = "接收 Webmention（application/x-www-form-urlencoded，source + target）")
    public ResponseEntity<Result<Void>> receive(@RequestParam("source") String source,
                                                @RequestParam("target") String target) {
        webmentionService.receive(source, target);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Result.ok());
    }

    @GetMapping("/articles/{articleId}/webmentions")
    @Operation(summary = "获取文章已验证的提及列表")
    public Result<List<WebmentionVO>> list(@PathVariable Long articleId) {
        return Result.ok(webmentionService.listByArticle(articleId));
    }
}
