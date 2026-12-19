package com.noframe.inspiration.controller;

import com.noframe.common.result.Result;
import com.noframe.inspiration.service.TelegramInspirationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * Telegram 灵感机器人 Webhook（公开接口，由 Telegram 服务器回调）。
 */
@RestController
@RequestMapping("/api/v1/webhook/telegram")
@RequiredArgsConstructor
@Tag(name = "Telegram 灵感机器人")
public class TelegramWebhookController {

    private static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";

    private final TelegramInspirationService telegramInspirationService;

    @PostMapping
    @Operation(summary = "接收 Telegram Bot Update（公开）")
    public Result<Void> receive(
            @RequestHeader(value = SECRET_HEADER, required = false) String secretToken,
            @RequestBody(required = false) String body) {
        telegramInspirationService.processUpdate(secretToken, body);
        return Result.ok();
    }

    @GetMapping("/image/{fileId}")
    @Operation(summary = "Telegram 图片代理（公开）")
    public ResponseEntity<StreamingResponseBody> image(@PathVariable String fileId) {
        TelegramInspirationService.ImageStream image = telegramInspirationService.openImage(fileId);
        if (image == null || image.stream() == null) {
            return ResponseEntity.notFound().build();
        }
        StreamingResponseBody body = outputStream -> {
            try (InputStream inputStream = image.stream()) {
                inputStream.transferTo(outputStream);
            }
        };
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .body(body);
    }
}
