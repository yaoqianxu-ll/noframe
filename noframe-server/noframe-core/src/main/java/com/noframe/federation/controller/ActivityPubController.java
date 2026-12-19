package com.noframe.federation.controller;

import com.noframe.federation.service.ActivityPubService;
import com.noframe.federation.signature.HttpSignatureException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * ActivityPub 公开端点（站点根路径，非 /api/v1）：Actor、Outbox、Followers、单篇 Article 与 Inbox。
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "ActivityPub")
public class ActivityPubController {

    private final ActivityPubService activityPubService;

    @GetMapping(value = "/ap/actor", produces = "application/activity+json")
    @Operation(summary = "获取本站 Person Actor")
    public ResponseEntity<String> actor() {
        return ResponseEntity.ok(activityPubService.actorJson());
    }

    @GetMapping(value = "/ap/outbox", produces = "application/activity+json")
    @Operation(summary = "获取 Outbox（无 page 返回集合，有 page 返回分页）")
    public ResponseEntity<String> outbox(@RequestParam(name = "page", required = false) Integer page) {
        if (page == null) {
            return ResponseEntity.ok(activityPubService.outboxCollectionJson());
        }
        return ResponseEntity.ok(activityPubService.outboxPageJson(page));
    }

    @GetMapping(value = "/ap/followers", produces = "application/activity+json")
    @Operation(summary = "获取关注者集合")
    public ResponseEntity<String> followers() {
        return ResponseEntity.ok(activityPubService.followersCollectionJson());
    }

    @GetMapping(value = "/ap/articles/{slug}", produces = "application/activity+json")
    @Operation(summary = "获取单篇文章 Article 对象")
    public ResponseEntity<String> article(@PathVariable String slug) {
        String body = activityPubService.articleJson(slug);
        if (body == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping(value = "/ap/inbox")
    @Operation(summary = "接收 ActivityPub 活动（Follow / Undo / Delete），校验 HTTP Signature")
    public ResponseEntity<Void> inbox(@RequestBody(required = false) byte[] body, HttpServletRequest request) {
        try {
            activityPubService.handleInbox(body, request);
            return ResponseEntity.status(HttpStatus.ACCEPTED).build();
        } catch (HttpSignatureException e) {
            log.warn("ActivityPub 验签失败: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        } catch (IllegalArgumentException e) {
            log.warn("ActivityPub 请求非法: {}", e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.warn("ActivityPub inbox 处理异常: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.ACCEPTED).build();
        }
    }
}
