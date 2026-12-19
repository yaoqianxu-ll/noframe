package com.noframe.question.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.question.dto.CreateQuestionRequest;
import com.noframe.question.entity.BlogQuestion;
import com.noframe.question.mapper.BlogQuestionMapper;
import com.noframe.question.vo.AdminQuestionVO;
import com.noframe.question.vo.QuestionVO;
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
 * 匿名提问箱服务：访客可匿名或登录提问，站长回答即通过公开（0 待回答 / 1 已通过 / 2 已拒绝）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionService {

    private static final int STATUS_PENDING = 0;
    private static final int STATUS_APPROVED = 1;
    private static final String DEFAULT_NICKNAME = "匿名访客";

    private final BlogQuestionMapper questionMapper;
    private final SysUserMapper userMapper;
    private final AdminNotificationService adminNotificationService;
    private final AdminReviewMailEventPublisher adminReviewMailEventPublisher;

    /**
     * 前台公开问答列表：仅返回已通过且有站长回答的记录。
     */
    public PageResult<QuestionVO> pagePublic(long page, long pageSize) {
        Page<BlogQuestion> result = questionMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<BlogQuestion>()
                        .eq(BlogQuestion::getStatus, STATUS_APPROVED)
                        .isNotNull(BlogQuestion::getAnswerContent)
                        .ne(BlogQuestion::getAnswerContent, "")
                        .orderByDesc(BlogQuestion::getAnswerTime)
                        .orderByDesc(BlogQuestion::getId));
        List<QuestionVO> records = result.getRecords().stream().map(this::toVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 提交提问：匿名或登录均可，默认进入待回答，并通知管理端。
     */
    @Transactional
    public QuestionVO create(Long userId, CreateQuestionRequest request) {
        String content = request.getContent().trim();
        String nickname = resolveNickname(userId, request.getNickname());

        BlogQuestion question = new BlogQuestion();
        question.setUserId(userId);
        question.setNickname(nickname);
        question.setContent(content);
        question.setStatus(STATUS_PENDING);
        questionMapper.insert(question);

        String noticeContent = "访客「" + nickname + "」在提问箱提问：" + content;
        adminNotificationService.notifyAdmins("QUESTION_REVIEW", "新的提问", noticeContent,
                "QUESTION", question.getId(), "/operations/questions?status=0");
        // 事务提交后再经 MQ 给管理员绑定邮箱发送邮件通知，避免回滚产生误发
        AdminReviewMailEvent mailEvent = new AdminReviewMailEvent("QUESTION_REVIEW", "新的提问",
                noticeContent, "/operations/questions?status=0");
        afterCommit(() -> adminReviewMailEventPublisher.publish(mailEvent));
        return toVO(question);
    }

    /**
     * 解析提问昵称：登录用户优先取昵称 / 用户名，匿名时取请求昵称（空则默认）。
     */
    private String resolveNickname(Long userId, String requestNickname) {
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                return displayName(user);
            }
        }
        String nickname = requestNickname == null ? null : requestNickname.trim();
        return StringUtils.hasText(nickname) ? nickname : DEFAULT_NICKNAME;
    }

    /**
     * 后台提问分页。
     */
    public PageResult<AdminQuestionVO> pageAdmin(long page, long pageSize, Integer status, String keyword) {
        LambdaQueryWrapper<BlogQuestion> wrapper = new LambdaQueryWrapper<BlogQuestion>()
                .orderByDesc(BlogQuestion::getId);
        if (status != null) {
            wrapper.eq(BlogQuestion::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(BlogQuestion::getContent, kw)
                    .or()
                    .like(BlogQuestion::getNickname, kw));
        }
        Page<BlogQuestion> result = questionMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<AdminQuestionVO> records = result.getRecords().stream().map(this::toAdminVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 站长回答：保存回答内容并直接公开（回答即通过）。
     */
    @Transactional
    public void answer(Long id, Long adminId, String content) {
        getOrThrow(id);
        String answerContent = content.trim();
        questionMapper.update(null, new LambdaUpdateWrapper<BlogQuestion>()
                .eq(BlogQuestion::getId, id)
                .set(BlogQuestion::getAnswerContent, answerContent)
                .set(BlogQuestion::getAnswerAdminId, adminId)
                .set(BlogQuestion::getAnswerTime, LocalDateTime.now())
                .set(BlogQuestion::getStatus, STATUS_APPROVED));
    }

    /**
     * 审核提问：通过 / 拒绝。
     */
    @Transactional
    public void updateStatus(Long id, Integer status) {
        getOrThrow(id);
        questionMapper.update(null, new LambdaUpdateWrapper<BlogQuestion>()
                .eq(BlogQuestion::getId, id)
                .set(BlogQuestion::getStatus, status));
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        questionMapper.deleteById(id);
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

    private BlogQuestion getOrThrow(Long id) {
        BlogQuestion question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "提问不存在");
        }
        return question;
    }

    private QuestionVO toVO(BlogQuestion question) {
        QuestionVO vo = new QuestionVO();
        vo.setId(question.getId());
        vo.setNickname(question.getNickname());
        vo.setContent(question.getContent());
        vo.setAnswerContent(question.getAnswerContent());
        vo.setAnswerTime(question.getAnswerTime());
        vo.setCreateTime(question.getCreateTime());
        if (question.getUserId() != null) {
            SysUser user = userMapper.selectById(question.getUserId());
            if (user != null) {
                vo.setAvatar(user.getAvatar());
            }
        }
        return vo;
    }

    private AdminQuestionVO toAdminVO(BlogQuestion question) {
        AdminQuestionVO vo = new AdminQuestionVO();
        vo.setId(question.getId());
        vo.setUserId(question.getUserId());
        vo.setNickname(question.getNickname());
        vo.setContent(question.getContent());
        vo.setStatus(question.getStatus());
        vo.setAnswerContent(question.getAnswerContent());
        vo.setAnswerTime(question.getAnswerTime());
        vo.setCreateTime(question.getCreateTime());
        if (question.getUserId() != null) {
            SysUser user = userMapper.selectById(question.getUserId());
            if (user != null) {
                vo.setEmail(user.getEmail());
            }
        }
        return vo;
    }

    private String displayName(SysUser user) {
        if (user == null) {
            return DEFAULT_NICKNAME;
        }
        if (StringUtils.hasText(user.getNickname())) {
            return user.getNickname();
        }
        return StringUtils.hasText(user.getUsername()) ? user.getUsername() : DEFAULT_NICKNAME;
    }
}
