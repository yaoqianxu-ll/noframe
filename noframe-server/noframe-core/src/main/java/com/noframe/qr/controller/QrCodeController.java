package com.noframe.qr.controller;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.ResultCode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 二维码生成接口（基于 ZXing）。
 *
 * <p>用于个人名片等场景的服务端二维码渲染：返回 PNG，同源加载便于前端导出图片。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/qr")
@Validated
@Tag(name = "二维码")
public class QrCodeController {

    private static final int MAX_TEXT_LENGTH = 500;
    private static final int MIN_SIZE = 80;
    private static final int MAX_SIZE = 600;
    private static final int DEFAULT_SIZE = 220;

    @GetMapping(produces = MediaType.IMAGE_PNG_VALUE)
    @RateLimit(key = "qr:render", limit = 120, windowSeconds = 60)
    @Operation(summary = "生成二维码 PNG")
    public ResponseEntity<byte[]> render(
            @RequestParam String text,
            @RequestParam(defaultValue = "220") @Min(MIN_SIZE) @Max(MAX_SIZE) int size) {
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "二维码内容不能为空");
        }
        String content = text.trim();
        if (content.length() > MAX_TEXT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "二维码内容过长");
        }
        int actualSize = Math.max(MIN_SIZE, Math.min(MAX_SIZE, size));
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.MARGIN, 1);
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, actualSize, actualSize, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                    .body(out.toByteArray());
        } catch (Exception e) {
            log.warn("二维码生成失败: text={}, error={}", content, e.getMessage());
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "二维码生成失败");
        }
    }
}
