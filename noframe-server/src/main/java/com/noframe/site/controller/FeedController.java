package com.noframe.site.controller;

import com.noframe.site.service.FeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * RSS / Atom 订阅源。
 */
@RestController
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;

    @GetMapping(value = {"/feed.xml", "/rss.xml"}, produces = "application/rss+xml;charset=UTF-8")
    public ResponseEntity<String> rss() {
        return feedResponse(feedService.rss());
    }

    @GetMapping(value = "/atom.xml", produces = "application/atom+xml;charset=UTF-8")
    public ResponseEntity<String> atom() {
        return feedResponse(feedService.atom());
    }

    private ResponseEntity<String> feedResponse(String xml) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(xml);
    }
}
