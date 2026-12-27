package com.noframe.statistics.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.Result;
import com.noframe.statistics.entity.SysOperationLog;
import com.noframe.statistics.mapper.SysOperationLogMapper;
import com.noframe.statistics.vo.OperationLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台操作日志接口。
 */
@RestController
@RequestMapping("/api/v1/admin/operation-logs")
@RequiredArgsConstructor
@Validated
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-操作日志")
public class AdminOperationLogController {

    private final SysOperationLogMapper operationLogMapper;

    @GetMapping
    @Operation(summary = "操作日志分页列表")
    public Result<PageResult<OperationLogVO>> page(
            @RequestParam(defaultValue = "1") @Min(1) long page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String username) {
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .orderByDesc(SysOperationLog::getCreateTime);
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(SysOperationLog::getOperation, value)
                    .or().like(SysOperationLog::getPath, value));
        }
        if (StringUtils.hasText(username)) {
            wrapper.like(SysOperationLog::getUsername, username.trim());
        }
        Page<SysOperationLog> result = operationLogMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<OperationLogVO> records = result.getRecords().stream().map(log -> {
            OperationLogVO vo = new OperationLogVO();
            vo.setId(log.getId());
            vo.setUserId(log.getUserId());
            vo.setUsername(log.getUsername());
            vo.setOperation(log.getOperation());
            vo.setMethod(log.getMethod());
            vo.setPath(log.getPath());
            vo.setIp(log.getIp());
            vo.setParams(log.getParams());
            vo.setCreateTime(log.getCreateTime());
            return vo;
        }).toList();
        return Result.ok(PageResult.of(records, result.getTotal(), page, pageSize));
    }
}
