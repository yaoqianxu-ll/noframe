package com.noframe.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.constant.RedisKeys;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.entity.SysNotification;
import com.noframe.notification.mapper.SysNotificationMapper;
import com.noframe.notification.mq.NotificationEventPublisher;
import com.noframe.notification.mq.NotificationPushEvent;
import com.noframe.notification.vo.NotificationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * 用户通知服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int BATCH_SIZE = 500;

    private final SysNotificationMapper notificationMapper;
    private final StringRedisTemplate redisTemplate;
    private final NotificationEventPublisher eventPublisher;

    @Transactional
    public NotificationVO create(Long userId, String type, String title, String content,
                                 String bizType, Long bizId, String link) {
        SysNotification notification = new SysNotification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content == null ? "" : content);
        notification.setBizType(bizType == null ? "" : bizType);
        notification.setBizId(bizId);
        notification.setLink(link == null ? "" : link);
        notification.setReadStatus(0);
        notification.setActionStatus(0);
        notificationMapper.insert(notification);
        applyLinkPlaceholder(notification);
        NotificationVO vo = toVO(notification);
        NotificationPushEvent event = new NotificationPushEvent(List.of(userId), List.of(vo));
        afterCommit(() -> {
            increaseUnread(userId);
            eventPublisher.publish(event);
        });
        return vo;
    }

    @Transactional
    public void createBatch(Collection<Long> userIds, String type, String title, String content,
                            String bizType, Long bizId, String link) {
        List<Long> distinctUserIds = userIds == null ? List.of()
                : userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctUserIds.isEmpty()) {
            return;
        }
        List<NotificationVO> notifications = new ArrayList<>(distinctUserIds.size());
        for (int start = 0; start < distinctUserIds.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, distinctUserIds.size());
            for (Long userId : distinctUserIds.subList(start, end)) {
                SysNotification notification = new SysNotification();
                notification.setUserId(userId);
                notification.setType(type);
                notification.setTitle(title);
                notification.setContent(content == null ? "" : truncate(content, 1000));
                notification.setBizType(bizType == null ? "" : bizType);
                notification.setBizId(bizId);
                notification.setLink(link == null ? "" : link);
                notification.setReadStatus(0);
                notification.setActionStatus(0);
                notificationMapper.insert(notification);
                applyLinkPlaceholder(notification);
                notifications.add(toVO(notification));
            }
        }
        NotificationPushEvent event = new NotificationPushEvent(distinctUserIds, notifications);
        afterCommit(() -> {
            for (Long userId : distinctUserIds) {
                increaseUnread(userId);
            }
            eventPublisher.publish(event);
        });
    }

    public PageResult<NotificationVO> pageMine(Long userId, long page, long pageSize, Integer readStatus) {
        LambdaQueryWrapper<SysNotification> wrapper = new LambdaQueryWrapper<SysNotification>()
                .eq(SysNotification::getUserId, userId)
                .orderByDesc(SysNotification::getId);
        if (readStatus != null) {
            wrapper.eq(SysNotification::getReadStatus, readStatus);
        }
        Page<SysNotification> result = notificationMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public List<NotificationVO> recent(Long userId) {
        List<SysNotification> list = notificationMapper.selectList(new LambdaQueryWrapper<SysNotification>()
                .eq(SysNotification::getUserId, userId)
                .orderByDesc(SysNotification::getId)
                .last("LIMIT 10"));
        return list.stream().map(this::toVO).toList();
    }

    public long unreadCount(Long userId) {
        String key = RedisKeys.notificationUnread(userId);
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return Long.parseLong(cached);
            }
        } catch (RuntimeException e) {
            log.warn("读取通知未读数缓存失败: {}", e.getMessage());
        }
        long count = countUnreadFromDb(userId);
        try {
            redisTemplate.opsForValue().set(key, String.valueOf(count));
        } catch (RuntimeException e) {
            log.warn("回填通知未读数缓存失败: {}", e.getMessage());
        }
        return count;
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        SysNotification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        if (!Objects.equals(notification.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该通知");
        }
        if (notification.getReadStatus() != null && notification.getReadStatus() == 1) {
            return;
        }
        notificationMapper.update(null, new LambdaUpdateWrapper<SysNotification>()
                .eq(SysNotification::getId, notificationId)
                .eq(SysNotification::getUserId, userId)
                .set(SysNotification::getReadStatus, 1)
                .set(SysNotification::getReadTime, LocalDateTime.now()));
        afterCommit(() -> decreaseUnread(userId));
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<SysNotification>()
                .eq(SysNotification::getUserId, userId)
                .eq(SysNotification::getReadStatus, 0)
                .set(SysNotification::getReadStatus, 1)
                .set(SysNotification::getReadTime, LocalDateTime.now()));
        afterCommit(() -> {
            try {
                redisTemplate.opsForValue().set(RedisKeys.notificationUnread(userId), "0");
            } catch (RuntimeException e) {
                log.warn("清零通知未读数缓存失败: {}", e.getMessage());
            }
        });
    }

    public SysNotification getOwned(Long userId, Long notificationId) {
        SysNotification notification = notificationMapper.selectById(notificationId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
        if (!Objects.equals(notification.getUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权操作该通知");
        }
        return notification;
    }

    @Transactional
    public void markAction(Long userId, Long notificationId, int actionStatus) {
        SysNotification notification = getOwned(userId, notificationId);
        boolean wasUnread = notification.getReadStatus() == null || notification.getReadStatus() == 0;
        notificationMapper.update(null, new LambdaUpdateWrapper<SysNotification>()
                .eq(SysNotification::getId, notification.getId())
                .set(SysNotification::getActionStatus, actionStatus)
                .set(SysNotification::getReadStatus, 1)
                .set(SysNotification::getReadTime, LocalDateTime.now()));
        if (wasUnread) {
            afterCommit(() -> decreaseUnread(userId));
        }
    }

    /**
     * 事务提交后再更新 Redis 计数并推送 WebSocket，避免回滚产生幽灵数据。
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

    private void applyLinkPlaceholder(SysNotification notification) {
        String link = notification.getLink();
        if (StringUtils.hasText(link) && link.contains("{id}")) {
            String resolved = link.replace("{id}", String.valueOf(notification.getId()));
            notification.setLink(resolved);
            notificationMapper.update(null, new LambdaUpdateWrapper<SysNotification>()
                    .eq(SysNotification::getId, notification.getId())
                    .set(SysNotification::getLink, resolved));
        }
    }

    private void increaseUnread(Long userId) {
        String key = RedisKeys.notificationUnread(userId);
        try {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                redisTemplate.opsForValue().increment(key);
            } else {
                redisTemplate.opsForValue().set(key, String.valueOf(countUnreadFromDb(userId)));
            }
        } catch (RuntimeException e) {
            log.warn("更新通知未读数缓存失败: {}", e.getMessage());
        }
    }

    private void decreaseUnread(Long userId) {
        String key = RedisKeys.notificationUnread(userId);
        try {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                Long value = redisTemplate.opsForValue().decrement(key);
                if (value != null && value < 0) {
                    redisTemplate.opsForValue().set(key, "0");
                }
            } else {
                redisTemplate.opsForValue().set(key, String.valueOf(countUnreadFromDb(userId)));
            }
        } catch (RuntimeException e) {
            log.warn("更新通知未读数缓存失败: {}", e.getMessage());
        }
    }

    private long countUnreadFromDb(Long userId) {
        Long count = notificationMapper.selectCount(new LambdaQueryWrapper<SysNotification>()
                .eq(SysNotification::getUserId, userId)
                .eq(SysNotification::getReadStatus, 0));
        return count == null ? 0 : count;
    }

    private NotificationVO toVO(SysNotification notification) {
        NotificationVO vo = new NotificationVO();
        vo.setId(notification.getId());
        vo.setType(notification.getType());
        vo.setTitle(notification.getTitle());
        vo.setContent(notification.getContent());
        vo.setBizType(notification.getBizType());
        vo.setBizId(notification.getBizId());
        vo.setLink(notification.getLink());
        vo.setReadStatus(notification.getReadStatus());
        vo.setActionStatus(notification.getActionStatus());
        vo.setCreateTime(notification.getCreateTime());
        vo.setReadTime(notification.getReadTime());
        return vo;
    }

    private String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }
}
