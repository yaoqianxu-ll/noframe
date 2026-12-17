package com.noframe.agent.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.stp.StpUtil;
import com.noframe.agent.dto.AgentRunRequest;
import com.noframe.agent.service.AgentRunService;
import com.noframe.agent.service.AgentToolService;
import com.noframe.agent.vo.AgentOptionsVO;
import com.noframe.agent.vo.AgentRunVO;
import com.noframe.common.ratelimit.RateLimit;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.common.util.IpUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 创作中心 AI Agent：写作与整理。
 */
@RestController
@RequestMapping("/api/v1/studio/agents")
@RequiredArgsConstructor
@Validated
@SaCheckLogin
@Tag(name = "创作中心-AI Agent")
public class StudioAgentController {

    private final AgentRunService runService;
    private final AgentToolService toolService;

    @GetMapping("/options")
    @Operation(summary = "Agent 工作台选项（文章 / 笔记 / 标签 / 分类）")
    public Result<AgentOptionsVO> options() {
        Long userId = StpUtil.getLoginIdAsLong();
        return Result.ok(toolService.options(userId, isAdmin()));
    }

    @PostMapping("/runs")
    @RateLimit(key = "studio:agent:run", limit = 5, windowSeconds = 600, byUser = true,
            message = "Agent 任务创建过于频繁，请稍后再试")
    @Operation(summary = "创建一次写作 / 整理任务（异步执行）")
    public Result<AgentRunVO> create(@Valid @RequestBody AgentRunRequest request) {
        return Result.ok(runService.create(request, StpUtil.getLoginIdAsLong(), isAdmin()));
    }

    @GetMapping("/runs")
    @Operation(summary = "我的 Agent 运行记录")
    public Result<PageResult<AgentRunVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize) {
        return Result.ok(runService.page(StpUtil.getLoginIdAsLong(), page, pageSize));
    }

    @GetMapping("/runs/{id}")
    @Operation(summary = "Agent 运行详情（含执行步骤与预览）")
    public Result<AgentRunVO> detail(@PathVariable Long id) {
        return Result.ok(runService.detail(StpUtil.getLoginIdAsLong(), id, isAdmin()));
    }

    @PostMapping("/runs/{id}/confirm")
    @Operation(summary = "确认预览并落库（写操作审计）")
    public Result<AgentRunVO> confirm(@PathVariable Long id, HttpServletRequest servletRequest) {
        return Result.ok(runService.confirm(StpUtil.getLoginIdAsLong(), id, isAdmin(),
                IpUtils.getClientIp(servletRequest)));
    }

    @PostMapping("/runs/{id}/cancel")
    @Operation(summary = "取消 Agent 任务")
    public Result<AgentRunVO> cancel(@PathVariable Long id) {
        return Result.ok(runService.cancel(StpUtil.getLoginIdAsLong(), id));
    }

    static boolean isAdmin() {
        return StpUtil.hasRole("ADMIN") || StpUtil.hasRole("SUPER_ADMIN");
    }
}
