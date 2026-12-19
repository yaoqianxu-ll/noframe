package com.noframe.federation.controller;

import com.noframe.federation.service.ActivityPubService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * WebFinger 端点：让 Mastodon 等联邦宇宙实例通过 acct 发现本站 Actor。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "ActivityPub-WebFinger")
public class WebFingerController {

    private final ActivityPubService activityPubService;

    @GetMapping(value = "/.well-known/webfinger", produces = "application/jrd+json")
    @Operation(summary = "WebFinger（resource=acct:<username>@<domain>）")
    public ResponseEntity<String> webfinger(@RequestParam(name = "resource", required = false) String resource) {
        String body = activityPubService.webfinger(resource);
        if (body == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(body);
    }
}
