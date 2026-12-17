package com.noframe.guestbook.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.guestbook.dto.CreateGuestbookRequest;
import com.noframe.guestbook.entity.BlogGuestbook;
import com.noframe.guestbook.mapper.BlogGuestbookMapper;
import com.noframe.guestbook.mq.GuestbookMailEvent;
import com.noframe.guestbook.mq.GuestbookMailEventPublisher;
import com.noframe.guestbook.vo.AdminGuestbookVO;
import com.noframe.guestbook.vo.GuestbookVO;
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

import java.time.LocalDateTime;
import java.util.List;

/**
 * 留言板服务：访客留言复用评论的审核流程（0 待审核 / 1 已通过 / 2 已拒绝）与限流策略，
 * 站长可回复、清除回复与删除留言。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GuestbookService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_APPROVED = 1;

    private final BlogGuestbookMapper guestbookMapper;
    private final SysUserMapper userMapper;
    private final AdminNotificationService adminNotificationService;
    private final GuestbookMailEventPublisher mailEventPublisher;

    /**
     * 前台留言列表：仅返回审核通过的留言。
     */
    public PageResult<GuestbookVO> pagePublic(long page, long pageSize) {
        Page<BlogGuestbook> result = guestbookMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<BlogGuestbook>()
                        .eq(BlogGuestbook::getStatus, STATUS_APPROVED)
                        .orderByDesc(BlogGuestbook::getCreateTime)
                        .orderByDesc(BlogGuestbook::getId));
        List<GuestbookVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 发表留言：与评论一致先进入待审核，并通知管理端。
     */
    @Transactional
    public GuestbookVO create(Long userId, CreateGuestbookRequest request) {
        String content = request.getContent().trim();
        BlogGuestbook message = new BlogGuestbook();
        message.setUserId(userId);
        message.setContent(content);
        message.setStatus(STATUS_PENDING);
        guestbookMapper.insert(message);

        SysUser user = userMapper.selectById(userId);
        String nickname = displayName(user);
        adminNotificationService.notifyAdmins("GUESTBOOK_REVIEW", "留言待审核",
                "用户「" + nickname + "」在留言板留言：" + content,
                "GUESTBOOK", message.getId(), "/operations/guestbook?status=0");
        // 事务提交后再经 MQ 给管理员绑定邮箱发送邮件通知，避免回滚产生误发
        GuestbookMailEvent mailEvent = new GuestbookMailEvent(message.getId(), userId, nickname, content);
        afterCommit(() -> mailEventPublisher.publish(mailEvent));
        return toVO(message);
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
     * 后台留言分页。
     */
    public PageResult<AdminGuestbookVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogGuestbook> wrapper = new LambdaQueryWrapper<BlogGuestbook>()
                .orderByDesc(BlogGuestbook::getId);
        if (status != null) {
            wrapper.eq(BlogGuestbook::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogGuestbook::getContent, keyword.trim());
        }
        Page<BlogGuestbook> result = guestbookMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<AdminGuestbookVO> records = result.getRecords().stream().map(this::toAdminVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 审核留言：通过 / 拒绝（与评论审核语义一致）。
     */
    @Transactional
    public void updateStatus(Long id, Integer status) {
        BlogGuestbook message = getOrThrow(id);
        if (message.getStatus() != null && message.getStatus().equals(status)) {
            return;
        }
        guestbookMapper.update(null, new LambdaUpdateWrapper<BlogGuestbook>()
                .eq(BlogGuestbook::getId, id)
                .set(BlogGuestbook::getStatus, status));
    }

    /**
     * 站长回复：保存或更新回复内容，直接公开（管理员回复无需审核）。
     */
    @Transactional
    public void reply(Long id, Long adminId, String content) {
        getOrThrow(id);
        guestbookMapper.update(null, new LambdaUpdateWrapper<BlogGuestbook>()
                .eq(BlogGuestbook::getId, id)
                .set(BlogGuestbook::getReplyContent, content.trim())
                .set(BlogGuestbook::getReplyAdminId, adminId)
                .set(BlogGuestbook::getReplyTime, LocalDateTime.now()));
    }

    /**
     * 清除站长回复。
     */
    @Transactional
    public void clearReply(Long id) {
        getOrThrow(id);
        guestbookMapper.update(null, new LambdaUpdateWrapper<BlogGuestbook>()
                .eq(BlogGuestbook::getId, id)
                .set(BlogGuestbook::getReplyContent, null)
                .set(BlogGuestbook::getReplyAdminId, null)
                .set(BlogGuestbook::getReplyTime, null));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        guestbookMapper.deleteById(id);
    }

    private BlogGuestbook getOrThrow(Long id) {
        BlogGuestbook message = guestbookMapper.selectById(id);
        if (message == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "留言不存在");
        }
        return message;
    }

    private GuestbookVO toVO(BlogGuestbook message) {
        GuestbookVO vo = new GuestbookVO();
        vo.setId(message.getId());
        vo.setUserId(message.getUserId());
        vo.setContent(message.getContent());
        vo.setReplyContent(message.getReplyContent());
        vo.setReplyTime(message.getReplyTime());
        vo.setCreateTime(message.getCreateTime());
        SysUser user = userMapper.selectById(message.getUserId());
        if (user != null) {
            vo.setNickname(displayName(user));
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }

    private AdminGuestbookVO toAdminVO(BlogGuestbook message) {
        AdminGuestbookVO vo = new AdminGuestbookVO();
        vo.setId(message.getId());
        vo.setUserId(message.getUserId());
        vo.setContent(message.getContent());
        vo.setStatus(message.getStatus());
        vo.setReplyContent(message.getReplyContent());
        vo.setReplyTime(message.getReplyTime());
        vo.setCreateTime(message.getCreateTime());
        SysUser user = userMapper.selectById(message.getUserId());
        if (user != null) {
            vo.setNickname(displayName(user));
            vo.setEmail(user.getEmail());
        }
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
