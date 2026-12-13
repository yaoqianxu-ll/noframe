package com.noframe.backup.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.backup.dto.ScheduledTaskRequest;
import com.noframe.backup.entity.SysScheduledTask;
import com.noframe.backup.mapper.SysScheduledTaskMapper;
import com.noframe.backup.vo.BackupVO;
import com.noframe.backup.vo.ScheduledTaskVO;
import com.noframe.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时备份任务：管理每日备份计划，并由调度线程按时触发。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduledTaskService {

    private static final String TYPE_BACKUP = "BACKUP";
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final SysScheduledTaskMapper taskMapper;
    private final BackupService backupService;

    public List<ScheduledTaskVO> list() {
        return taskMapper.selectList(new LambdaQueryWrapper<SysScheduledTask>()
                        .orderByDesc(SysScheduledTask::getCreateTime))
                .stream().map(this::toVO).toList();
    }

    public ScheduledTaskVO create(ScheduledTaskRequest request) {
        SysScheduledTask task = new SysScheduledTask();
        applyRequest(task, request);
        task.setTaskType(TYPE_BACKUP);
        task.setNextRunTime(task.getStatus() == 1 ? nextRun(task.getCronExpression(), LocalDateTime.now()) : null);
        taskMapper.insert(task);
        return toVO(task);
    }

    public ScheduledTaskVO update(Long id, ScheduledTaskRequest request) {
        SysScheduledTask task = require(id);
        applyRequest(task, request);
        task.setNextRunTime(task.getStatus() == 1 ? nextRun(task.getCronExpression(), LocalDateTime.now()) : null);
        taskMapper.updateById(task);
        return toVO(task);
    }

    public void updateStatus(Long id, Integer status) {
        SysScheduledTask task = require(id);
        task.setStatus(status);
        task.setNextRunTime(status == 1 ? nextRun(task.getCronExpression(), LocalDateTime.now()) : null);
        taskMapper.updateById(task);
    }

    public void delete(Long id) {
        require(id);
        taskMapper.deleteById(id);
    }

    /**
     * 立即执行一次，不改变原有的下次执行时间。
     */
    public ScheduledTaskVO runNow(Long id) {
        SysScheduledTask task = require(id);
        execute(task, false);
        return toVO(task);
    }

    /**
     * 每 30 秒检查一次是否有到期的备份任务。
     */
    @Scheduled(fixedDelayString = "${noframe.backup.schedule-check-ms:30000}")
    public void tick() {
        LocalDateTime now = LocalDateTime.now();
        List<SysScheduledTask> tasks = taskMapper.selectList(new LambdaQueryWrapper<SysScheduledTask>()
                .eq(SysScheduledTask::getStatus, 1));
        for (SysScheduledTask task : tasks) {
            if (task.getNextRunTime() == null) {
                task.setNextRunTime(nextRun(task.getCronExpression(), now));
                taskMapper.updateById(task);
                continue;
            }
            if (!task.getNextRunTime().isAfter(now)) {
                execute(task, true);
            }
        }
    }

    private void execute(SysScheduledTask task, boolean scheduled) {
        LocalDateTime startedAt = LocalDateTime.now();
        try {
            BackupVO backup = backupService.createScheduled(task.getRetentionDays());
            task.setLastStatus("SUCCESS");
            task.setLastMessage("备份完成：" + backup.getName());
        } catch (Exception e) {
            task.setLastStatus("FAILED");
            task.setLastMessage(truncate(e.getMessage()));
            log.warn("定时备份执行失败: id={}, name={}", task.getId(), task.getName(), e);
        }
        task.setLastRunTime(startedAt);
        if (scheduled) {
            boolean busy = "FAILED".equals(task.getLastStatus())
                    && task.getLastMessage() != null
                    && task.getLastMessage().contains("正在进行");
            task.setNextRunTime(busy
                    ? LocalDateTime.now().plusMinutes(5)
                    : nextRun(task.getCronExpression(), LocalDateTime.now()));
        }
        taskMapper.updateById(task);
    }

    private void applyRequest(SysScheduledTask task, ScheduledTaskRequest request) {
        String[] parts = request.getDailyTime().split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);
        String cron = String.format("0 %d %d * * ?", minute, hour);
        // 提前校验 Cron，避免写入无法解析的计划
        nextRun(cron, LocalDateTime.now());
        task.setName(request.getName().trim());
        task.setCronExpression(cron);
        task.setRetentionDays(request.getRetentionDays());
        task.setStatus(request.getStatus());
    }

    private LocalDateTime nextRun(String cron, LocalDateTime from) {
        try {
            LocalDateTime next = CronExpression.parse(cron).next(from);
            if (next == null) {
                throw new IllegalArgumentException("无法计算下次执行时间");
            }
            return next;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "执行时间不正确");
        }
    }

    private SysScheduledTask require(Long id) {
        SysScheduledTask task = taskMapper.selectById(id);
        if (task == null) {
            throw new BusinessException(404, "定时任务不存在");
        }
        return task;
    }

    private ScheduledTaskVO toVO(SysScheduledTask task) {
        ScheduledTaskVO vo = new ScheduledTaskVO();
        vo.setId(task.getId());
        vo.setName(task.getName());
        vo.setTaskType(task.getTaskType());
        vo.setDailyTime(toDailyTime(task.getCronExpression()));
        vo.setCronExpression(task.getCronExpression());
        vo.setRetentionDays(task.getRetentionDays());
        vo.setStatus(task.getStatus());
        vo.setLastRunTime(task.getLastRunTime());
        vo.setLastStatus(task.getLastStatus());
        vo.setLastMessage(task.getLastMessage());
        vo.setNextRunTime(task.getNextRunTime());
        vo.setCreateTime(task.getCreateTime());
        return vo;
    }

    /**
     * 把每天执行的 Cron 还原为 HH:mm；非每日计划时返回原始 Cron。
     */
    private String toDailyTime(String cron) {
        try {
            String[] parts = cron.trim().split("\\s+");
            if (parts.length == 6 && "0".equals(parts[0]) && "*".equals(parts[3])
                    && "*".equals(parts[4]) && "?".equals(parts[5])) {
                return String.format("%02d:%02d", Integer.parseInt(parts[2]), Integer.parseInt(parts[1]));
            }
        } catch (RuntimeException ignored) {
            // 无法解析时回退展示原始 Cron
        }
        return StringUtils.hasText(cron) ? cron : "";
    }

    private String truncate(String message) {
        String value = StringUtils.hasText(message) ? message : "执行失败";
        return value.length() > MAX_MESSAGE_LENGTH ? value.substring(0, MAX_MESSAGE_LENGTH) : value;
    }
}
