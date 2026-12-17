package com.noframe.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.entity.AdminNotification;
import com.noframe.notification.mapper.AdminNotificationMapper;
import com.noframe.notification.mq.AdminNotificationEventPublisher;
import com.noframe.notification.mq.AdminNotificationPushEvent;
import com.noframe.notification.vo.AdminNotificationVO;
import com.noframe.user.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 管理端审核通知服务：所有需要审核的业务与用户注册统一走这里发通知，经 MQ 推送给在线管理员。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminNotificationService {

    private final AdminNotificationMapper notificationMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final AdminNotificationEventPublisher eventPublisher;

    /**
     * 向所有启用中的管理员发送一条审核 / 注册通知。
     * 通知记录随业务事务落库，事务提交后再经 RabbitMQ 推送给在线管理员。
     */
    @Transactional
    public void notifyAdmins(String type, String title, String content, String bizType, Long bizId, String link) {
        List<Long> adminIds = userRoleMapper.selectActiveAdminUserIds();
        if (adminIds == null || adminIds.isEmpty()) {
            return;
        }
        String safeTitle = truncate(title == null ? "" : title, 200);
        String safeContent = truncate(content == null ? "" : content, 1000);
        String safeBizType = bizType == null ? "" : bizType;
        String safeLink = truncate(link == null ? "" : link, 500);
        List<AdminNotificationVO> notifications = new ArrayList<>(adminIds.size());
        for (Long adminId : adminIds) {
            AdminNotification notification = new AdminNotification();
            notification.setUserId(adminId);
            notification.setType(type);
            notification.setTitle(safeTitle);
            notification.setContent(safeContent);
            notification.setBizType(safeBizType);
            notification.setBizId(bizId);
            notification.setLink(safeLink);
            notification.setReadStatus(0);
            notificationMapper.insert(notification);
            notifications.add(toVO(notification));
        }
        AdminNotificationPushEvent event = new AdminNotificationPushEvent(adminIds, notifications);
        afterCommit(() -> eventPublisher.publish(event));
    }

    public PageResult<AdminNotificationVO> page(Long adminId, long page, long pageSize, Integer readStatus) {
        LambdaQueryWrapper<AdminNotification> wrapper = new LambdaQueryWrapper<AdminNotification>()
                .eq(AdminNotification::getUserId, adminId)
                .orderByDesc(AdminNotification::getId);
        if (readStatus != null) {
            wrapper.eq(AdminNotification::getReadStatus, readStatus);
        }
        Page<AdminNotification> result = notificationMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public List<AdminNotificationVO> recent(Long adminId) {
        List<AdminNotification> list = notificationMapper.selectList(new LambdaQueryWrapper<AdminNotification>()
                .eq(AdminNotification::getUserId, adminId)
                .orderByDesc(AdminNotification::getId)
                .last("LIMIT 20"));
        return list.stream().map(this::toVO).toList();
    }

    public long unreadCount(Long adminId) {
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<AdminNotification>()
                .eq(AdminNotification::getUserId, adminId)
                .eq(AdminNotification::getReadStatus, 0));
        return count == null ? 0 : count;
    }

    @Transactional
    public void markRead(Long adminId, Long notificationId) {
        AdminNotification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        if (!Objects.equals(notification.getUserId(), adminId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该通知");
        }
        if (notification.getReadStatus() != null && notification.getReadStatus() == 1) {
            return;
        }
        notificationMapper.update(null, new LambdaUpdateWrapper<AdminNotification>()
                .eq(AdminNotification::getId, notificationId)
                .eq(AdminNotification::getUserId, adminId)
                .set(AdminNotification::getReadStatus, 1)
                .set(AdminNotification::getReadTime, LocalDateTime.now()));
    }

    @Transactional
    public void markAllRead(Long adminId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<AdminNotification>()
                .eq(AdminNotification::getUserId, adminId)
                .eq(AdminNotification::getReadStatus, 0)
                .set(AdminNotification::getReadStatus, 1)
                .set(AdminNotification::getReadTime, LocalDateTime.now()));
    }

    /**
     * 事务提交后再投递 MQ，避免回滚产生幽灵通知。
     */
    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private AdminNotificationVO toVO(AdminNotification notification) {
        AdminNotificationVO vo = new AdminNotificationVO();
        vo.setId(notification.getId());
        vo.setType(notification.getType());
        vo.setTitle(notification.getTitle());
        vo.setContent(notification.getContent());
        vo.setBizType(notification.getBizType());
        vo.setBizId(notification.getBizId());
        vo.setLink(notification.getLink());
        vo.setReadStatus(notification.getReadStatus());
        vo.setReadTime(notification.getReadTime());
        vo.setCreateTime(notification.getCreateTime());
        return vo;
    }

    private String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
