package com.noframe.auth.controller;

import com.noframe.auth.dto.OAuthExchangeRequest;
import com.noframe.auth.service.OAuthService;
import com.noframe.auth.vo.OAuthAuthorizeVO;
import com.noframe.auth.vo.OAuthExchangeVO;
import com.noframe.auth.vo.OAuthProviderVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.Result;
import com.noframe.common.util.IpUtils;
import com.noframe.site.service.SiteUrlProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 第三方登录接口（GitHub / Gitee OAuth2）。
 */
@RestController
@RequestMapping("/api/v1/auth/oauth")
@RequiredArgsConstructor
@Tag(name = "第三方登录", description = "GitHub / Gitee OAuth 登录")
public class OAuthController {

    private final OAuthService oauthService;
    private final SiteUrlProvider siteUrlProvider;

    @GetMapping("/providers")
    @Operation(summary = "获取已启用的第三方登录平台")
    public Result<List<OAuthProviderVO>> providers() {
        return Result.ok(oauthService.providers());
    }

    @GetMapping("/{provider}/authorize")
    @RateLimit(key = "oauth:authorize", limit = 30, windowSeconds = 60)
    @Operation(summary = "获取第三方平台授权地址")
    public Result<OAuthAuthorizeVO> authorize(@PathVariable String provider,
                                              @RequestParam(required = false) String redirect) {
        return Result.ok(oauthService.authorize(provider, redirect));
    }

    @GetMapping("/{provider}/callback")
    @Operation(summary = "第三方登录回调（重定向前端 OAuth 回调页）")
    public ResponseEntity<Void> callback(@PathVariable String provider,
                                         @RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        String siteUrl = siteUrlProvider.domain();
        try {
            if (error != null && !error.isBlank()) {
                throw new IllegalStateException("第三方登录已取消或授权失败");
            }
            if (code == null || code.isBlank() || state == null || state.isBlank()) {
                throw new IllegalStateException("第三方登录回调参数不完整");
            }
            String exchangeCode = oauthService.handleCallback(provider, code.trim(), state.trim());
            String target = siteUrl + "/oauth/callback?code="
                    + URLEncoder.encode(exchangeCode, StandardCharsets.UTF_8)
                    + "&provider=" + URLEncoder.encode(provider.toLowerCase(), StandardCharsets.UTF_8);
            return redirect(target);
        } catch (Exception e) {
            String message = e.getMessage() == null || e.getMessage().isBlank()
                    ? "第三方登录失败，请稍后重试" : e.getMessage();
            String target = siteUrl + "/oauth/callback?error="
                    + URLEncoder.encode(message, StandardCharsets.UTF_8);
            return redirect(target);
        }
    }

    @PostMapping("/exchange")
    @RateLimit(key = "oauth:exchange", limit = 20, windowSeconds = 60)
    @Operation(summary = "使用一次性交换码换取登录令牌")
    public Result<OAuthExchangeVO> exchange(@Valid @RequestBody OAuthExchangeRequest request,
                                            HttpServletRequest servletRequest) {
        String userAgent = servletRequest.getHeader("User-Agent");
        return Result.ok(oauthService.exchange(request.getCode().trim(),
                IpUtils.getClientIp(servletRequest), userAgent == null ? "" : userAgent));
    }

    private ResponseEntity<Void> redirect(String target) {
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
    }
}
