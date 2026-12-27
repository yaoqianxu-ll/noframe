package com.noframe.backup.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.annotation.SaMode;
import com.noframe.backup.dto.ScheduledTaskRequest;
import com.noframe.backup.service.ScheduledTaskService;
import com.noframe.backup.vo.ScheduledTaskVO;
import com.noframe.common.dto.StatusUpdateRequest;
import com.noframe.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台定时任务接口（每日数据库备份）。
 */
@RestController
@RequestMapping("/api/v1/admin/scheduled-tasks")
@RequiredArgsConstructor
@SaCheckRole(value = {"ADMIN", "SUPER_ADMIN", "READONLY"}, mode = SaMode.OR)
@Tag(name = "后台-定时任务")
public class AdminScheduledTaskController {

    private final ScheduledTaskService scheduledTaskService;

    @GetMapping
    @Operation(summary = "定时任务列表")
    public Result<List<ScheduledTaskVO>> list() {
        return Result.ok(scheduledTaskService.list());
    }

    @PostMapping
    @Operation(summary = "新建定时任务")
    public Result<ScheduledTaskVO> create(@Valid @RequestBody ScheduledTaskRequest request) {
        return Result.ok(scheduledTaskService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "编辑定时任务")
    public Result<ScheduledTaskVO> update(@PathVariable Long id,
                                          @Valid @RequestBody ScheduledTaskRequest request) {
        return Result.ok(scheduledTaskService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "启用 / 停用定时任务")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody StatusUpdateRequest request) {
        scheduledTaskService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除定时任务")
    public Result<Void> delete(@PathVariable Long id) {
        scheduledTaskService.delete(id);
        return Result.ok();
    }

    @PostMapping("/{id}/run")
    @Operation(summary = "立即执行一次")
    public Result<ScheduledTaskVO> runNow(@PathVariable Long id) {
        return Result.ok(scheduledTaskService.runNow(id));
    }
}
