package com.noframe.comment.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.comment.dto.CreateCommentRequest;
import com.noframe.comment.entity.BlogComment;
import com.noframe.comment.mapper.BlogCommentMapper;
import com.noframe.comment.util.CommentMentionParser;
import com.noframe.comment.vo.AdminCommentVO;
import com.noframe.comment.vo.CommentVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.mq.UserMailEvent;
import com.noframe.notification.mq.UserMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 评论服务：发表、回复、审核与删除。
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final BlogCommentMapper commentMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final SysUserMapper userMapper;
    private final NotificationService notificationService;
    private final AdminNotificationService adminNotificationService;
    private final AdminReviewMailEventPublisher adminReviewMailEventPublisher;
    private final UserMailEventPublisher userMailEventPublisher;

    @Transactional
    public void create(Long userId, CreateCommentRequest request) {
        BlogArticle article = articleMapper.selectById(request.getArticleId());
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        long parentId = request.getParentId() == null ? 0L : request.getParentId();
        long rootId = 0L;
        BlogComment parent = null;
        if (parentId > 0) {
            parent = commentMapper.selectById(parentId);
            if (parent == null || !parent.getArticleId().equals(request.getArticleId())
                    || parent.getStatus() == null || parent.getStatus() != 1) {
                throw new BusinessException("回复的评论不存在或未通过审核");
            }
            rootId = parent.getRootId() != null && parent.getRootId() > 0 ? parent.getRootId() : parent.getId();
        }

        BlogComment comment = new BlogComment();
        comment.setArticleId(request.getArticleId());
        comment.setUserId(userId);
        comment.setParentId(parentId);
        comment.setRootId(rootId);
        comment.setContent(request.getContent().trim());
        comment.setStatus(0);
        commentMapper.insert(comment);

        SysUser commenter = userMapper.selectById(userId);
        String commenterName = "用户";
        if (commenter != null) {
            commenterName = StringUtils.hasText(commenter.getNickname())
                    ? commenter.getNickname() : commenter.getUsername();
        }
        String noticeContent = "用户「" + commenterName + "」在《" + article.getTitle() + "》下发表了评论："
                + comment.getContent();
        adminNotificationService.notifyAdmins("COMMENT_REVIEW", "评论待审核", noticeContent,
                "COMMENT", comment.getId(), "/operations/comments?status=0");
        AdminReviewMailEvent mailEvent = new AdminReviewMailEvent("COMMENT_REVIEW", "评论待审核",
                noticeContent, "/operations/comments?status=0");
        afterCommit(() -> adminReviewMailEventPublisher.publish(mailEvent));
    }

    /**
     * 前台评论树：仅返回审核通过的评论。
     */
    public List<CommentVO> listByArticle(Long articleId) {
        List<BlogComment> comments = commentMapper.selectList(new LambdaQueryWrapper<BlogComment>()
                .eq(BlogComment::getArticleId, articleId)
                .eq(BlogComment::getStatus, 1)
                .orderByAsc(BlogComment::getCreateTime)
                .orderByAsc(BlogComment::getId));
        if (comments.isEmpty()) {
            return List.of();
        }
        Map<Long, CommentVO> voMap = new LinkedHashMap<>();
        for (BlogComment comment : comments) {
            voMap.put(comment.getId(), toVO(comment));
        }
        List<CommentVO> roots = new ArrayList<>();
        for (BlogComment comment : comments) {
            CommentVO vo = voMap.get(comment.getId());
            if (comment.getRootId() != null && comment.getRootId() > 0) {
                CommentVO root = voMap.get(comment.getRootId());
                if (root != null) {
                    root.getReplies().add(vo);
                }
            } else {
                roots.add(vo);
            }
        }
        roots.sort(Comparator.comparing(CommentVO::getCreateTime).reversed());
        return roots;
    }

    public PageResult<AdminCommentVO> pageAdmin(long page, long pageSize, Integer status,
                                                Long articleId, String keyword) {
        LambdaQueryWrapper<BlogComment> wrapper = new LambdaQueryWrapper<BlogComment>()
                .orderByDesc(BlogComment::getCreateTime);
        if (status != null) {
            wrapper.eq(BlogComment::getStatus, status);
        }
        if (articleId != null) {
            wrapper.eq(BlogComment::getArticleId, articleId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogComment::getContent, keyword.trim());
        }
        Page<BlogComment> result = commentMapper.selectPage(new Page<>(page, pageSize), wrapper);
        List<AdminCommentVO> records = result.getRecords().stream().map(this::toAdminVO).toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        BlogComment comment = getOrThrow(id);
        int oldStatus = comment.getStatus() == null ? 0 : comment.getStatus();
        if (oldStatus == status) {
            return;
        }
        commentMapper.update(null, new LambdaUpdateWrapper<BlogComment>()
                .eq(BlogComment::getId, id)
                .set(BlogComment::getStatus, status));
        if (oldStatus != 1 && status == 1) {
            articleMapper.changeCommentCount(comment.getArticleId(), 1);
            // 审核通过后才通知作者与共创者，避免未展示的评论提前打扰
            BlogArticle article = articleMapper.selectById(comment.getArticleId());
            if (article != null) {
                BlogComment parent = null;
                if (comment.getParentId() != null && comment.getParentId() > 0) {
                    parent = commentMapper.selectById(comment.getParentId());
                }
                Set<Long> alreadyNotified = notifyArticleCommented(
                        article, comment.getUserId(), parent, comment.getContent());
                // 审核通过后解析 @昵称 并发送提及通知（避免与评论/回复通知重复打扰）
                notifyCommentMentions(article, comment, alreadyNotified);
            }
        } else if (oldStatus == 1 && status != 1) {
            articleMapper.changeCommentCount(comment.getArticleId(), -1);
        }
        if (status == 1 || status == 2) {
            notifyCommentReviewResult(comment, status == 1);
        }
    }

    /**
     * 审核结果邮件通知评论作者（用户已绑定邮箱时）。
     */
    private void notifyCommentReviewResult(BlogComment comment, boolean passed) {
        SysUser author = comment.getUserId() == null ? null : userMapper.selectById(comment.getUserId());
        if (author == null || !StringUtils.hasText(author.getEmail())) {
            return;
        }
        BlogArticle article = articleMapper.selectById(comment.getArticleId());
        String targetTitle = article == null ? "" : article.getTitle();
        String link = article == null || !StringUtils.hasText(article.getSlug())
                ? "/journal" : "/journal/" + article.getSlug() + "#comments";
        UserMailEvent mail = new UserMailEvent(author.getEmail(), "REVIEW_RESULT", displayName(author),
                "评论", targetTitle, comment.getContent(), passed, "", null, link);
        afterCommit(() -> userMailEventPublisher.publish(mail));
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

    @Transactional
    public void delete(Long id) {
        BlogComment comment = getOrThrow(id);
        List<BlogComment> toDelete;
        if (comment.getRootId() != null && comment.getRootId() > 0) {
            toDelete = List.of(comment);
        } else {
            toDelete = commentMapper.selectList(new LambdaQueryWrapper<BlogComment>()
                    .eq(BlogComment::getArticleId, comment.getArticleId())
                    .and(w -> w.eq(BlogComment::getId, id).or().eq(BlogComment::getRootId, id)));
        }
        long approvedCount = toDelete.stream()
                .filter(item -> item.getStatus() != null && item.getStatus() == 1)
                .count();
        commentMapper.deleteBatchIds(toDelete.stream().map(BlogComment::getId).toList());
        if (approvedCount > 0) {
            articleMapper.changeCommentCount(comment.getArticleId(), -(int) approvedCount);
        }
        // 根评论删除时，将孤儿回复一并清理
        if (comment.getRootId() != null && comment.getRootId() == 0) {
            commentMapper.delete(new LambdaQueryWrapper<BlogComment>()
                    .eq(BlogComment::getArticleId, comment.getArticleId())
                    .eq(BlogComment::getRootId, id));
        }
    }

    private BlogComment getOrThrow(Long id) {
        BlogComment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        return comment;
    }

    private CommentVO toVO(BlogComment comment) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setArticleId(comment.getArticleId());
        vo.setUserId(comment.getUserId());
        vo.setContent(comment.getContent());
        vo.setParentId(comment.getParentId());
        vo.setRootId(comment.getRootId());
        vo.setCreateTime(comment.getCreateTime());
        SysUser user = userMapper.selectById(comment.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        return vo;
    }

    private AdminCommentVO toAdminVO(BlogComment comment) {
        AdminCommentVO vo = new AdminCommentVO();
        vo.setId(comment.getId());
        vo.setArticleId(comment.getArticleId());
        vo.setUserId(comment.getUserId());
        vo.setContent(comment.getContent());
        vo.setParentId(comment.getParentId());
        vo.setRootId(comment.getRootId());
        vo.setStatus(comment.getStatus());
        vo.setCreateTime(comment.getCreateTime());
        BlogArticle article = articleMapper.selectById(comment.getArticleId());
        if (article != null) {
            vo.setArticleTitle(article.getTitle());
        }
        SysUser user = userMapper.selectById(comment.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setEmail(user.getEmail());
        }
        return vo;
    }

    private Set<Long> notifyArticleCommented(BlogArticle article, Long actorId,
                                             BlogComment parent, String content) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (article.getAuthorId() != null) {
            recipients.add(article.getAuthorId());
        }
        recipients.addAll(collaboratorMapper.selectUserIdsByArticleId(article.getId()));
        recipients.remove(null);
        recipients.remove(actorId);

        Set<Long> notified = new LinkedHashSet<>();
        String link = "/journal/" + article.getSlug() + "#comments";
        String excerpt = commentExcerpt(content);
        String actorNickname = displayName(userMapper.selectById(actorId));

        if (!recipients.isEmpty()) {
            notificationService.createBatch(recipients, "ARTICLE_COMMENT", "新的文章评论",
                    actorNickname + " 评论了你的文章《" + article.getTitle() + "》：" + excerpt,
                    "ARTICLE", article.getId(), link);
            notified.addAll(recipients);
        }

        Long parentAuthorId = parent == null ? null : parent.getUserId();
        if (parentAuthorId != null && !Objects.equals(parentAuthorId, actorId)
                && !recipients.contains(parentAuthorId)) {
            notificationService.create(parentAuthorId, "ARTICLE_COMMENT", "新的回复",
                    actorNickname + " 回复了你的评论：" + excerpt,
                    "ARTICLE", article.getId(), link);
            notified.add(parentAuthorId);
        }
        return notified;
    }

    /**
     * 解析评论里的 @昵称，给被提及的用户发送站内通知。
     *
     * <p>去重策略：
     * <ul>
     *     <li>排除评论作者自己；</li>
     *     <li>同一用户被多次 @ 只发一次（LinkedHashSet 去重）；</li>
     *     <li>若被提及者本就会收到本条评论的「评论 / 回复」通知（{@code alreadyNotified}），
     *         不再重复发送提及通知，避免同一评论两连打扰。</li>
     * </ul>
     * 账号匹配优先 nickname，无匹配时再退回 username。
     */
    private void notifyCommentMentions(BlogArticle article, BlogComment comment, Set<Long> alreadyNotified) {
        List<String> mentions = CommentMentionParser.extractMentions(comment.getContent());
        if (mentions.isEmpty()) {
            return;
        }
        List<SysUser> candidates = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .and(w -> w.in(SysUser::getNickname, mentions).or().in(SysUser::getUsername, mentions)));
        if (candidates.isEmpty()) {
            return;
        }

        // 逐个 @ 名字解析用户：nickname 优先，未命中再退回 username（忽略大小写）
        Set<Long> recipientIds = new LinkedHashSet<>();
        for (String name : mentions) {
            SysUser matched = null;
            for (SysUser user : candidates) {
                if (StringUtils.hasText(user.getNickname()) && user.getNickname().equalsIgnoreCase(name)) {
                    matched = user;
                    break;
                }
            }
            if (matched == null) {
                for (SysUser user : candidates) {
                    if (StringUtils.hasText(user.getUsername()) && user.getUsername().equalsIgnoreCase(name)) {
                        matched = user;
                        break;
                    }
                }
            }
            Long userId = matched == null ? null : matched.getId();
            if (userId == null
                    || Objects.equals(userId, comment.getUserId())
                    || alreadyNotified.contains(userId)) {
                continue;
            }
            recipientIds.add(userId);
        }
        if (recipientIds.isEmpty()) {
            return;
        }

        String actorNickname = displayName(userMapper.selectById(comment.getUserId()));
        String excerpt = commentExcerpt(comment.getContent());
        String link = "/journal/" + article.getSlug() + "#comments";
        notificationService.createBatch(recipientIds, "COMMENT_MENTION", "有人在评论中提到了你",
                actorNickname + " 在《" + article.getTitle() + "》的评论中 @ 了你：" + excerpt,
                "ARTICLE", article.getId(), link);
    }

    private String commentExcerpt(String content) {
        if (!StringUtils.hasText(content)) {
            return "";
        }
        String normalized = content.replace("\r", " ").replace("\n", " ").trim();
        return normalized.length() > 60 ? normalized.substring(0, 60) : normalized;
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
