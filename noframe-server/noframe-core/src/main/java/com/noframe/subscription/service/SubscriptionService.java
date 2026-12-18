package com.noframe.subscription.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.series.entity.BlogSeries;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.subscription.entity.BlogSubscription;
import com.noframe.subscription.mapper.BlogSubscriptionMapper;
import com.noframe.subscription.vo.SubscriptionStatusVO;
import com.noframe.subscription.vo.SubscriptionVO;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 专栏 / 标签订阅服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionService {

    /** 订阅目标类型：专栏 */
    public static final String TARGET_SERIES = "SERIES";

    /** 订阅目标类型：标签 */
    public static final String TARGET_TAG = "TAG";

    private final BlogSubscriptionMapper subscriptionMapper;
    private final BlogSeriesMapper seriesMapper;
    private final BlogTagMapper tagMapper;

    /**
     * 订阅目标；已订阅时直接返回当前状态（幂等）。
     */
    @Transactional
    public SubscriptionStatusVO subscribe(Long userId, String targetType, Long targetId) {
        String type = normalizeType(targetType);
        ensureTargetExists(type, targetId);
        if (!subscriptionMapper.exists(sameTarget(userId, type, targetId))) {
            BlogSubscription subscription = new BlogSubscription();
            subscription.setUserId(userId);
            subscription.setTargetType(type);
            subscription.setTargetId(targetId);
            try {
                subscriptionMapper.insert(subscription);
            } catch (DuplicateKeyException e) {
                // 并发重复订阅：唯一索引兜底，视为已订阅
                log.debug("重复订阅已忽略: userId={}, {}#{}", userId, type, targetId);
            }
        }
        return status(userId, type, targetId);
    }

    /**
     * 取消订阅；未订阅时直接成功（幂等）。
     */
    @Transactional
    public void unsubscribe(Long userId, String targetType, Long targetId) {
        String type = normalizeType(targetType);
        subscriptionMapper.delete(sameTarget(userId, type, targetId));
    }

    /**
     * 当前用户对某目标的订阅状态 + 该目标的订阅者总数。
     */
    public SubscriptionStatusVO status(Long userId, String targetType, Long targetId) {
        String type = normalizeType(targetType);
        SubscriptionStatusVO vo = new SubscriptionStatusVO();
        vo.setSubscribed(userId != null && subscriptionMapper.exists(sameTarget(userId, type, targetId)));
        Long count = subscriptionMapper.selectCount(new LambdaQueryWrapper<BlogSubscription>()
                .eq(BlogSubscription::getTargetType, type)
                .eq(BlogSubscription::getTargetId, targetId));
        vo.setSubscriberCount(count == null ? 0 : count);
        return vo;
    }

    /**
     * 当前用户的订阅列表（含目标名称 / Slug）；目标已被删除的订阅不返回。
     */
    public List<SubscriptionVO> mine(Long userId) {
        List<BlogSubscription> subscriptions = subscriptionMapper.selectList(
                new LambdaQueryWrapper<BlogSubscription>()
                        .eq(BlogSubscription::getUserId, userId)
                        .orderByDesc(BlogSubscription::getId));
        if (subscriptions.isEmpty()) {
            return List.of();
        }
        Set<Long> seriesIds = subscriptions.stream()
                .filter(item -> TARGET_SERIES.equals(item.getTargetType()))
                .map(BlogSubscription::getTargetId)
                .collect(Collectors.toSet());
        Set<Long> tagIds = subscriptions.stream()
                .filter(item -> TARGET_TAG.equals(item.getTargetType()))
                .map(BlogSubscription::getTargetId)
                .collect(Collectors.toSet());
        Map<Long, BlogSeries> seriesMap = new HashMap<>();
        if (!seriesIds.isEmpty()) {
            for (BlogSeries series : seriesMapper.selectBatchIds(seriesIds)) {
                seriesMap.put(series.getId(), series);
            }
        }
        Map<Long, BlogTag> tagMap = new HashMap<>();
        if (!tagIds.isEmpty()) {
            for (BlogTag tag : tagMapper.selectBatchIds(tagIds)) {
                tagMap.put(tag.getId(), tag);
            }
        }
        List<SubscriptionVO> result = new ArrayList<>(subscriptions.size());
        for (BlogSubscription subscription : subscriptions) {
            SubscriptionVO vo = new SubscriptionVO();
            vo.setId(subscription.getId());
            vo.setTargetType(subscription.getTargetType());
            vo.setTargetId(subscription.getTargetId());
            vo.setCreateTime(subscription.getCreateTime());
            if (TARGET_SERIES.equals(subscription.getTargetType())) {
                BlogSeries series = seriesMap.get(subscription.getTargetId());
                if (series == null) {
                    continue;
                }
                vo.setTargetName(series.getTitle());
                vo.setTargetSlug(series.getSlug());
            } else {
                BlogTag tag = tagMap.get(subscription.getTargetId());
                if (tag == null) {
                    continue;
                }
                vo.setTargetName(tag.getName());
                vo.setTargetSlug(tag.getSlug());
            }
            result.add(vo);
        }
        return result;
    }

    /**
     * 按目标类型与目标 ID 集合查询订阅关系（发布通知时按专栏 / 标签批量取订阅者）。
     */
    public List<BlogSubscription> listByTargets(String targetType, Collection<Long> targetIds) {
        if (targetIds == null || targetIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = targetIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return subscriptionMapper.selectList(new LambdaQueryWrapper<BlogSubscription>()
                .eq(BlogSubscription::getTargetType, normalizeType(targetType))
                .in(BlogSubscription::getTargetId, ids));
    }

    private LambdaQueryWrapper<BlogSubscription> sameTarget(Long userId, String type, Long targetId) {
        return new LambdaQueryWrapper<BlogSubscription>()
                .eq(BlogSubscription::getUserId, userId)
                .eq(BlogSubscription::getTargetType, type)
                .eq(BlogSubscription::getTargetId, targetId);
    }

    private String normalizeType(String targetType) {
        String type = targetType == null ? "" : targetType.trim().toUpperCase(Locale.ROOT);
        if (!TARGET_SERIES.equals(type) && !TARGET_TAG.equals(type)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "订阅目标类型仅支持 SERIES 或 TAG");
        }
        return type;
    }

    private void ensureTargetExists(String type, Long targetId) {
        if (targetId == null || targetId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "订阅目标 ID 不合法");
        }
        if (TARGET_SERIES.equals(type)) {
            if (seriesMapper.selectById(targetId) == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "专栏不存在");
            }
            return;
        }
        if (tagMapper.selectById(targetId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "标签不存在");
        }
    }
}
