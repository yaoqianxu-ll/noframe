package com.noframe.friendlink.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.friendlink.dto.FriendLinkApplyRequest;
import com.noframe.friendlink.dto.FriendLinkUpdateRequest;
import com.noframe.friendlink.entity.BlogFriendLink;
import com.noframe.friendlink.mapper.BlogFriendLinkMapper;
import com.noframe.friendlink.vo.AdminFriendLinkVO;
import com.noframe.friendlink.vo.FriendLinkVO;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 友链服务：访客申请复用评论 / 留言板的审核流程（0 待审核 / 1 已通过 / 2 已拒绝）与限流策略，
 * 站长可审核、编辑与删除友链，前台仅展示审核通过的友链。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FriendLinkService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_APPROVED = 1;

    private final BlogFriendLinkMapper friendLinkMapper;
    private final SysUserMapper userMapper;
    private final AdminNotificationService adminNotificationService;
    private final AdminReviewMailEventPublisher adminReviewMailEventPublisher;

    /**
     * 前台友链列表：仅返回审核通过的友链，按排序值升序、ID 升序。
     */
    public List<FriendLinkVO> listPublic() {
        List<BlogFriendLink> links = friendLinkMapper.selectList(
                new LambdaQueryWrapper<BlogFriendLink>()
                        .eq(BlogFriendLink::getStatus, STATUS_APPROVED)
                        .orderByAsc(BlogFriendLink::getSort)
                        .orderByAsc(BlogFriendLink::getId));
        return links.stream().map(this::toVO).toList();
    }

    /**
     * 申请友链：与评论 / 留言一致先进入待审核，并通知管理端。
     */
    @Transactional
    public void apply(Long userId, FriendLinkApplyRequest request) {
        String name = request.getName().trim();
        String url = request.getUrl().trim();
        String avatar = StringUtils.hasText(request.getAvatar()) ? request.getAvatar().trim() : "";
        String description = StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : "";

        BlogFriendLink link = new BlogFriendLink();
        link.setName(name);
        link.setUrl(url);
        link.setAvatar(avatar);
        link.setDescription(description);
        link.setApplicantId(userId);
        link.setStatus(STATUS_PENDING);
        link.setSort(0);
        friendLinkMapper.insert(link);

        SysUser applicant = userMapper.selectById(userId);
        String nickname = displayName(applicant);
        String noticeContent = "用户「" + nickname + "」申请友链：" + name + "（" + url + "）";
        adminNotificationService.notifyAdmins("FRIENDLINK_REVIEW", "友链申请待审核", noticeContent,
                "FRIENDLINK", link.getId(), "/operations/friend-links?status=0");
        // 事务提交后再经 MQ 给管理员绑定邮箱发送邮件通知，避免回滚产生误发
        AdminReviewMailEvent mailEvent = new AdminReviewMailEvent("FRIENDLINK_REVIEW", "友链申请待审核",
                noticeContent, "/operations/friend-links?status=0");
        afterCommit(() -> adminReviewMailEventPublisher.publish(mailEvent));
    }

    /**
     * 事务提交后再执行（无事务时立即执行）。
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

    /**
     * 后台友链分页：支持状态过滤与站点名称 / 地址关键词搜索。
     */
    public PageResult<AdminFriendLinkVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogFriendLink> wrapper = new LambdaQueryWrapper<BlogFriendLink>()
                .orderByDesc(BlogFriendLink::getId);
        if (status != null) {
            wrapper.eq(BlogFriendLink::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(BlogFriendLink::getName, kw).or().like(BlogFriendLink::getUrl, kw));
        }
        Page<BlogFriendLink> result = friendLinkMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<AdminFriendLinkVO> records = result.getRecords().stream().map(this::toAdminVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 审核友链：通过 / 拒绝（与评论 / 留言审核语义一致）。
     */
    @Transactional
    public void updateStatus(Long id, Integer status) {
        BlogFriendLink link = getOrThrow(id);
        if (link.getStatus() != null && link.getStatus().equals(status)) {
            return;
        }
        BlogFriendLink update = new BlogFriendLink();
        update.setId(id);
        update.setStatus(status);
        friendLinkMapper.updateById(update);
    }

    /**
     * 编辑友链：更新名称、地址、头像、简介、排序与状态，null 字段不覆盖。
     */
    @Transactional
    public void update(Long id, FriendLinkUpdateRequest request) {
        getOrThrow(id);
        BlogFriendLink update = new BlogFriendLink();
        update.setId(id);
        if (request.getName() != null) {
            update.setName(request.getName().trim());
        }
        if (request.getUrl() != null) {
            update.setUrl(request.getUrl().trim());
        }
        if (request.getAvatar() != null) {
            update.setAvatar(request.getAvatar().trim());
        }
        if (request.getDescription() != null) {
            update.setDescription(request.getDescription().trim());
        }
        if (request.getSort() != null) {
            update.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            update.setStatus(request.getStatus());
        }
        friendLinkMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        friendLinkMapper.deleteById(id);
    }

    private BlogFriendLink getOrThrow(Long id) {
        BlogFriendLink link = friendLinkMapper.selectById(id);
        if (link == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "友链不存在");
        }
        return link;
    }

    private FriendLinkVO toVO(BlogFriendLink link) {
        FriendLinkVO vo = new FriendLinkVO();
        vo.setId(link.getId());
        vo.setName(link.getName());
        vo.setUrl(link.getUrl());
        vo.setAvatar(link.getAvatar());
        vo.setDescription(link.getDescription());
        vo.setSort(link.getSort());
        return vo;
    }

    private AdminFriendLinkVO toAdminVO(BlogFriendLink link) {
        AdminFriendLinkVO vo = new AdminFriendLinkVO();
        vo.setId(link.getId());
        vo.setName(link.getName());
        vo.setUrl(link.getUrl());
        vo.setAvatar(link.getAvatar());
        vo.setDescription(link.getDescription());
        vo.setApplicantId(link.getApplicantId());
        vo.setStatus(link.getStatus());
        vo.setSort(link.getSort());
        vo.setCreateTime(link.getCreateTime());
        SysUser applicant = link.getApplicantId() == null ? null : userMapper.selectById(link.getApplicantId());
        vo.setApplicantNickname(displayName(applicant));
        return vo;
    }

    private String displayName(SysUser user) {
        if (user == null) {
            return "匿名用户";
        }
        if (StringUtils.hasText(user.getNickname())) {
            return user.getNickname();
        }
        return StringUtils.hasText(user.getUsername()) ? user.getUsername() : "匿名用户";
    }
}
