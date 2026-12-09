package com.noframe.site.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.noframe.common.result.Result;
import com.noframe.common.util.IpUtils;
import com.noframe.site.service.BannerService;
import com.noframe.site.service.SiteConfigService;
import com.noframe.site.vo.BannerVO;
import com.noframe.site.vo.FooterVO;
import com.noframe.statistics.dto.VisitRequest;
import com.noframe.statistics.service.VisitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 前台站点信息接口。
 */
@RestController
@RequestMapping("/api/v1/site")
@RequiredArgsConstructor
@Tag(name = "站点", description = "站点配置、Footer 与 Banner 公开接口")
public class SiteController {

    private final SiteConfigService siteConfigService;
    private final BannerService bannerService;
    private final VisitService visitService;

    @GetMapping("/config")
    @Operation(summary = "获取站点配置")
    public Result<Map<String, Map<String, String>>> config() {
        return Result.ok(siteConfigService.getPublicConfig());
    }

    @GetMapping("/footer")
    @Operation(summary = "获取 Footer 动态配置")
    public Result<FooterVO> footer() {
        return Result.ok(siteConfigService.getFooter());
    }

    @GetMapping("/banners")
    @Operation(summary = "按位置获取启用中的 Banner")
    public Result<List<BannerVO>> banners(@RequestParam(defaultValue = "home") String position) {
        return Result.ok(bannerService.listPublic(position));
    }

    @PostMapping("/banners/{id}/click")
    @Operation(summary = "Banner 点击统计")
    public Result<Void> click(@PathVariable Long id) {
        bannerService.recordClick(id);
        return Result.ok();
    }

    @PostMapping("/visit")
    @Operation(summary = "上报页面访问（60 秒内同 IP 同路径去重）")
    public Result<Void> visit(@Valid @RequestBody VisitRequest request, HttpServletRequest servletRequest) {
        Long userId = StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        String userAgent = servletRequest.getHeader("User-Agent");
        String referer = servletRequest.getHeader("Referer");
        visitService.record(request, IpUtils.getClientIp(servletRequest),
                userAgent == null ? "" : userAgent, referer == null ? "" : referer, userId);
        return Result.ok();
    }
}
