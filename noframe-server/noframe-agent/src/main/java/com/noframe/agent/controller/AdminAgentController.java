package com.noframe.agent.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.agent.service.AgentAuditService;
import com.noframe.agent.service.AgentRunService;
import com.noframe.agent.vo.AgentAuditDetailVO;
import com.noframe.agent.vo.AgentAuditVO;
import com.noframe.agent.vo.AgentRunVO;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 Agent 审计：查看全部运行与写操作审计记录。
 */
@RestController
@RequestMapping("/api/v1/admin/agents")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-AI Agent 审计")
public class AdminAgentController {

    private final AgentRunService runService;
    private final AgentAuditService auditService;

    @GetMapping("/runs")
    @Operation(summary = "全部 Agent 运行记录")
    public Result<PageResult<AgentRunVO>> runs(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String status) {
        return Result.ok(runService.pageAll(page, pageSize, userId, status));
    }

    @GetMapping("/runs/{id}")
    @Operation(summary = "Agent 运行详情")
    public Result<AgentRunVO> run(@PathVariable Long id) {
        return Result.ok(runService.detail(0L, id, true));
    }

    @GetMapping("/audits")
    @Operation(summary = "Agent 写操作审计记录")
    public Result<PageResult<AgentAuditVO>> audits(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) long pageSize,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer success) {
        return Result.ok(auditService.page(page, pageSize, userId, success));
    }

    @GetMapping("/audits/{id}")
    @Operation(summary = "Agent 写操作审计详情（含变更前后内容）")
    public Result<AgentAuditDetailVO> audit(@PathVariable Long id) {
        return Result.ok(auditService.detail(id));
    }
}
