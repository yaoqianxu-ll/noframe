package com.noframe.observability;

import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内网告警入口：供 Alertmanager 调用，再转发到飞书 / 钉钉。
 */
@RestController
@RequestMapping("/api/v1/internal/alerts")
@RequiredArgsConstructor
@Tag(name = "内部告警")
public class AlertWebhookController {

    private final AlertWebhookService alertWebhookService;

    @PostMapping("/alertmanager")
    @Operation(summary = "接收 Alertmanager Webhook 并转发")
    public Result<Void> receive(@RequestHeader(value = "Authorization", required = false) String authorization,
                                @RequestBody AlertmanagerPayload payload) {
        alertWebhookService.handle(authorization, payload);
        return Result.ok();
    }
}
