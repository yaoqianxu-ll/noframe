package com.noframe.article.service;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleCollaborator;
import com.noframe.article.entity.BlogArticleVersion;
import com.noframe.article.entity.BlogArticleInvite;
import com.noframe.article.entity.BlogArticleTag;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleInviteMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.article.vo.AdjacentArticlesVO;
import com.noframe.article.vo.ArticleVO;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.notification.mq.AdminReviewMailEvent;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.notification.service.NotificationService;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.service.SearchIndexService;
import com.noframe.series.entity.BlogSeries;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.service.UserLocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 文章服务：前台读取、后台内容维护、用户创作与审核。
 */
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogTagMapper tagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final BlogArticleInviteMapper inviteMapper;
    private final NotificationService notificationService;
    private final AdminNotificationService adminNotificationService;
    private final SearchIndexService searchIndexService;
    private final ApplicationEventPublisher eventPublisher;
    private final UserLocationService userLocationService;
    private final ArticleVersionService versionService;
    private final BlogSeriesMapper seriesMapper;
    private final AdminReviewMailEventPublisher adminReviewMailEventPublisher;

    public PageResult<ArticleVO> pagePublic(long page, long pageSize, Long categoryId, Long tagId,
                                            String keyword, Boolean recommend) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2);
        if (categoryId != null) {
            wrapper.eq(BlogArticle::getCategoryId, categoryId);
        }
        if (recommend != null) {
            wrapper.eq(BlogArticle::getIsRecommend, recommend ? 1 : 0);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogArticle::getTitle, value).or().like(BlogArticle::getSummary, value));
        }
        if (tagId != null) {
            List<Long> ids = articleTagMapper.selectArticleIdsByTagId(tagId);
            if (ids.isEmpty()) {
                return PageResult.of(List.of(), 0, page, pageSize);
            }
            wrapper.in(BlogArticle::getId, ids);
        }
        wrapper.orderByDesc(BlogArticle::getIsTop)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId);
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(article -> publicVO(article, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public PageResult<ArticleVO> searchPublic(long page, long pageSize, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return PageResult.of(List.of(), 0, page, pageSize);
        }
        return pagePublic(page, pageSize, null, null, keyword, null);
    }

    /**
     * 某位作者已发布的文章（公开主页 / 我的发布）。
     */
    public PageResult<ArticleVO> pagePublishedByUser(Long authorId, long page, long pageSize) {
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<BlogArticle>()
                        .eq(BlogArticle::getAuthorId, authorId)
                        .eq(BlogArticle::getStatus, 1)
                        .eq(BlogArticle::getReviewStatus, 2)
                        .orderByDesc(BlogArticle::getIsTop)
                        .orderByDesc(BlogArticle::getPublishTime)
                        .orderByDesc(BlogArticle::getId));
        return PageResult.of(result.getRecords().stream().map(article -> toVO(article, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public ArticleVO publicDetailById(Long id) {
        BlogArticle article = getOrThrow(id);
        if (!isPublic(article)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        increaseViewCount(id);
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        return publicVO(article, true);
    }

    public ArticleVO publicDetailBySlug(String slug) {
        BlogArticle article = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug));
        if (article == null || !isPublic(article)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        increaseViewCount(article.getId());
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        return publicVO(article, true);
    }

    public PageResult<ArticleVO> pageAdmin(long page, long pageSize, Integer status,
                                           Long categoryId, String keyword) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .orderByDesc(BlogArticle::getUpdateTime)
                .orderByDesc(BlogArticle::getId);
        if (status != null) {
            wrapper.eq(BlogArticle::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(BlogArticle::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogArticle::getTitle, keyword.trim());
        }
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(article -> toVO(article, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public ArticleVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true);
    }

    /**
     * 其他业务（收藏列表等）复用文章摘要映射。
     */
    public ArticleVO toSummary(BlogArticle article) {
        return toVO(article, false);
    }

    @Transactional
    public ArticleVO create(ArticleRequest request, Long authorId) {
        validateCategory(request.getCategoryId());
        BlogArticle article = new BlogArticle();
        applyRequest(article, request);
        article.setAuthorId(authorId);
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setFavoriteCount(0L);
        article.setCommentCount(0L);
        if (article.getStatus() == null) {
            article.setStatus(0);
        }
        if (article.getStatus() == 3) {
            LocalDateTime scheduled = request.getScheduledPublishTime();
            validateScheduledPublish(scheduled);
            article.setScheduledPublishTime(scheduled);
        } else {
            article.setScheduledPublishTime(null);
        }
        article.setReviewStatus(2);
        article.setReviewRemark("");
        if (article.getStatus() == 1) {
            article.setPublishTime(LocalDateTime.now());
        }
        if (isPublic(article)) {
            article.setPublishLocation(userLocationService.resolve(article.getAuthorId()));
        }
        articleMapper.insert(article);
        saveTags(article.getId(), request.getTagIds());
        versionService.record(article, authorId, articleRemark(article));
        searchIndexService.syncArticleAfterCommit(article.getId());
        if (isPublic(article)) {
            publishArticlePublished(article);
        }
        return toVO(article, true);
    }

    @Transactional
    public ArticleVO update(Long id, ArticleRequest request) {
        BlogArticle article = getOrThrow(id);
        boolean wasPublic = isPublic(article);
        validateCategory(request.getCategoryId());
        applyRequest(article, request);
        if (article.getReviewStatus() == null) {
            article.setReviewStatus(2);
        }
        if (article.getStatus() != null && article.getStatus() == 3) {
            LocalDateTime scheduled = request.getScheduledPublishTime() != null
                    ? request.getScheduledPublishTime() : article.getScheduledPublishTime();
            validateScheduledPublish(scheduled);
            article.setScheduledPublishTime(scheduled);
            article.setReviewStatus(2);
        } else {
            article.setScheduledPublishTime(null);
        }
        if (article.getStatus() != null && article.getStatus() == 1 && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        if (!wasPublic && isPublic(article) && !StringUtils.hasText(article.getPublishLocation())) {
            article.setPublishLocation(userLocationService.resolve(article.getAuthorId()));
        }
        articleMapper.updateById(article);
        saveTags(id, request.getTagIds());
        versionService.record(article, currentEditorId(), articleRemark(article));
        searchIndexService.syncArticleAfterCommit(id);
        if (!wasPublic && isPublic(article)) {
            publishArticlePublished(article);
        }
        return toVO(article, true);
    }

    /**
     * Agent 整理落库：保留文章当前发布 / 审核状态，仅更新内容与元数据。
     * 与普通 update 不同，编辑器显式传入，确保异步 Agent 线程也能正确记录版本作者。
     * 调用方必须先完成作者或管理员权限校验。
     */
    @Transactional
    public ArticleVO agentUpdate(Long id, ArticleRequest request, Long editorId) {
        BlogArticle article = getOrThrow(id);
        boolean wasPublic = isPublic(article);
        validateCategory(request.getCategoryId());
        applyRequest(article, request);
        if (article.getStatus() != null && article.getStatus() == 3) {
            LocalDateTime scheduled = request.getScheduledPublishTime() != null
                    ? request.getScheduledPublishTime() : article.getScheduledPublishTime();
            if (scheduled == null) {
                article.setStatus(0);
                article.setReviewStatus(0);
                article.setScheduledPublishTime(null);
            } else {
                validateScheduledPublish(scheduled);
                article.setScheduledPublishTime(scheduled);
            }
        } else {
            article.setScheduledPublishTime(null);
        }
        if (article.getStatus() != null && article.getStatus() == 1 && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        if (!wasPublic && isPublic(article) && !StringUtils.hasText(article.getPublishLocation())) {
            article.setPublishLocation(userLocationService.resolve(article.getAuthorId()));
        }
        articleMapper.updateById(article);
        saveTags(id, request.getTagIds());
        versionService.record(article, editorId, "AI Agent 整理");
        searchIndexService.syncArticleAfterCommit(id);
        if (!wasPublic && isPublic(article)) {
            publishArticlePublished(article);
        }
        return toVO(article, true);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        articleTagMapper.delete(new LambdaQueryWrapper<BlogArticleTag>().eq(BlogArticleTag::getArticleId, id));
        collaboratorMapper.delete(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, id));
        inviteMapper.delete(new LambdaQueryWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getArticleId, id));
        versionService.deleteByArticle(id);
        articleMapper.deleteById(id);
        searchIndexService.removeAfterCommit(SearchContentType.ARTICLE, id);
    }

    public void updateStatus(Long id, Integer status) {
        updateStatus(id, status, null);
    }

    @Transactional
    public void updateStatus(Long id, Integer status, LocalDateTime scheduledPublishTime) {
        BlogArticle article = getOrThrow(id);
        boolean wasPublic = isPublic(article);
        LambdaUpdateWrapper<BlogArticle> wrapper = new LambdaUpdateWrapper<BlogArticle>()
                .eq(BlogArticle::getId, id)
                .set(BlogArticle::getStatus, status);
        LocalDateTime publishTime = article.getPublishTime();
        if (status == 3) {
            LocalDateTime scheduled = scheduledPublishTime != null
                    ? scheduledPublishTime : article.getScheduledPublishTime();
            validateScheduledPublish(scheduled);
            wrapper.set(BlogArticle::getReviewStatus, 2)
                    .set(BlogArticle::getScheduledPublishTime, scheduled);
            publishTime = null;
        } else {
            wrapper.set(BlogArticle::getScheduledPublishTime, null);
        }
        if (status == 1) {
            wrapper.set(BlogArticle::getReviewStatus, 2);
            if (publishTime == null) {
                publishTime = LocalDateTime.now();
                wrapper.set(BlogArticle::getPublishTime, publishTime);
            }
            if (!wasPublic && !StringUtils.hasText(article.getPublishLocation())) {
                wrapper.set(BlogArticle::getPublishLocation,
                        userLocationService.resolve(article.getAuthorId()));
            }
        }
        articleMapper.update(null, wrapper);
        if (status == 1 && !wasPublic) {
            article.setStatus(1);
            article.setReviewStatus(2);
            article.setPublishTime(publishTime);
            article.setScheduledPublishTime(null);
            publishArticlePublished(article);
        }
        searchIndexService.syncArticleAfterCommit(id);
    }

    /**
     * 定时任务调用：发布所有到达预约时间的文章。
     */
    @Transactional
    public int publishDueArticles() {
        LocalDateTime now = LocalDateTime.now();
        List<BlogArticle> due = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 3)
                .isNotNull(BlogArticle::getScheduledPublishTime)
                .le(BlogArticle::getScheduledPublishTime, now));
        int published = 0;
        for (BlogArticle article : due) {
            LocalDateTime publishTime = article.getScheduledPublishTime() == null
                    ? now : article.getScheduledPublishTime();
            LambdaUpdateWrapper<BlogArticle> wrapper = new LambdaUpdateWrapper<BlogArticle>()
                    .eq(BlogArticle::getId, article.getId())
                    .eq(BlogArticle::getStatus, 3)
                    .set(BlogArticle::getStatus, 1)
                    .set(BlogArticle::getReviewStatus, 2)
                    .set(BlogArticle::getPublishTime, publishTime)
                    .set(BlogArticle::getScheduledPublishTime, null);
            if (!StringUtils.hasText(article.getPublishLocation())) {
                String location = userLocationService.resolve(article.getAuthorId());
                article.setPublishLocation(location);
                wrapper.set(BlogArticle::getPublishLocation, location);
            }
            if (articleMapper.update(null, wrapper) <= 0) {
                continue;
            }
            article.setStatus(1);
            article.setReviewStatus(2);
            article.setPublishTime(publishTime);
            article.setScheduledPublishTime(null);
            searchIndexService.syncArticleAfterCommit(article.getId());
            publishArticlePublished(article);
            published++;
        }
        return published;
    }

    // ------------------------------------------------------------------
    // 创作中心
    // ------------------------------------------------------------------

    public PageResult<ArticleVO> pageStudio(Long userId, long page, long pageSize,
                                            Integer status, Integer reviewStatus, String keyword) {
        List<Long> collaboratedIds = collaboratorMapper.selectArticleIdsByUserId(userId);
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> {
            w.eq(BlogArticle::getAuthorId, userId);
            if (!collaboratedIds.isEmpty()) {
                w.or().in(BlogArticle::getId, collaboratedIds);
            }
        });
        if (status != null) {
            wrapper.eq(BlogArticle::getStatus, status);
        }
        if (reviewStatus != null) {
            wrapper.eq(BlogArticle::getReviewStatus, reviewStatus);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogArticle::getTitle, value).or().like(BlogArticle::getSummary, value));
        }
        wrapper.orderByDesc(BlogArticle::getUpdateTime).orderByDesc(BlogArticle::getId);
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream()
                        .map(article -> toVO(article, false, userId)).toList(),
                result.getTotal(), page, pageSize);
    }

    public java.util.Map<String, Long> studioStats(Long userId) {
        List<Long> collaboratedIds = collaboratorMapper.selectArticleIdsByUserId(userId);
        LambdaQueryWrapper<BlogArticle> base = new LambdaQueryWrapper<>();
        base.and(w -> {
            w.eq(BlogArticle::getAuthorId, userId);
            if (!collaboratedIds.isEmpty()) {
                w.or().in(BlogArticle::getId, collaboratedIds);
            }
        });
        long total = articleMapper.selectCount(base);
        long pending = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .and(w -> {
                    w.eq(BlogArticle::getAuthorId, userId);
                    if (!collaboratedIds.isEmpty()) {
                        w.or().in(BlogArticle::getId, collaboratedIds);
                    }
                })
                .eq(BlogArticle::getReviewStatus, 1));
        long published = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .and(w -> {
                    w.eq(BlogArticle::getAuthorId, userId);
                    if (!collaboratedIds.isEmpty()) {
                        w.or().in(BlogArticle::getId, collaboratedIds);
                    }
                })
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2));
        long collab = collaboratedIds.isEmpty() ? 0L : articleMapper.selectCount(
                new LambdaQueryWrapper<BlogArticle>()
                        .in(BlogArticle::getId, collaboratedIds)
                        .ne(BlogArticle::getAuthorId, userId));
        return java.util.Map.of("total", total, "pending", pending, "published", published, "collab", collab);
    }

    public ArticleVO detailForUser(Long id, Long userId) {
        BlogArticle article = getOrThrow(id);
        requireReadable(article, userId);
        return toVO(article, true, userId);
    }

    @Transactional
    public ArticleVO createByUser(ArticleRequest request, Long userId) {
        validateCategory(request.getCategoryId());
        BlogArticle article = new BlogArticle();
        applyRequest(article, request);
        article.setAuthorId(userId);
        article.setIsTop(0);
        article.setIsRecommend(0);
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setFavoriteCount(0L);
        article.setCommentCount(0L);
        boolean submit = request.getStatus() != null && request.getStatus() == 1;
        LocalDateTime scheduled = submit ? request.getScheduledPublishTime() : null;
        if (scheduled != null) {
            validateScheduledPublish(scheduled);
        }
        article.setStatus(0);
        article.setReviewStatus(submit ? 1 : 0);
        article.setReviewRemark("");
        article.setPublishTime(null);
        article.setScheduledPublishTime(scheduled);
        articleMapper.insert(article);
        saveTags(article.getId(), request.getTagIds());
        saveOwner(article.getId(), userId);
        versionService.record(article, userId, submit ? "提交审核" : "保存草稿");
        if (submit) {
            notifyArticlePending(article, userId);
        }
        searchIndexService.syncArticleAfterCommit(article.getId());
        return toVO(article, true, userId);
    }

    @Transactional
    public ArticleVO updateByUser(Long id, ArticleRequest request, Long userId) {
        BlogArticle article = getOrThrow(id);
        requireReadable(article, userId);
        validateCategory(request.getCategoryId());
        applyRequest(article, request);
        article.setIsTop(0);
        article.setIsRecommend(0);
        boolean submit = request.getStatus() != null && request.getStatus() == 1;
        LocalDateTime scheduled = submit ? request.getScheduledPublishTime() : null;
        if (scheduled != null) {
            validateScheduledPublish(scheduled);
        }
        article.setStatus(0);
        article.setPublishTime(null);
        article.setScheduledPublishTime(scheduled);
        if (submit) {
            article.setReviewStatus(1);
            article.setReviewRemark("");
            article.setReviewerId(null);
            article.setReviewTime(null);
        } else {
            article.setReviewStatus(0);
        }
        articleMapper.updateById(article);
        saveTags(id, request.getTagIds());
        versionService.record(article, userId, submit ? "重新提交审核" : "保存草稿");
        if (submit) {
            notifyArticlePending(article, userId);
        }
        searchIndexService.syncArticleAfterCommit(id);
        return toVO(article, true, userId);
    }

    /**
     * 创作中心回滚到历史版本：回滚后作为草稿继续编辑。
     */
    @Transactional
    public ArticleVO rollbackByUser(Long id, Long versionId, Long userId) {
        BlogArticle article = getOrThrow(id);
        requireReadable(article, userId);
        BlogArticleVersion version = versionService.requireVersionForStudio(id, versionId, userId);
        applyVersion(article, version);
        article.setStatus(0);
        article.setReviewStatus(0);
        article.setReviewRemark("");
        article.setReviewerId(null);
        article.setReviewTime(null);
        article.setPublishTime(null);
        article.setScheduledPublishTime(null);
        article.setIsTop(0);
        article.setIsRecommend(0);
        articleMapper.updateById(article);
        saveTags(id, versionService.parseTagIds(version.getTagIds()));
        versionService.record(article, userId, "回滚到 v" + version.getVersionNo());
        searchIndexService.syncArticleAfterCommit(id);
        return toVO(article, true, userId);
    }

    /**
     * 管理端回滚：恢复正文与元数据，保留当前发布 / 预约状态。
     */
    @Transactional
    public ArticleVO rollbackAdmin(Long id, Long versionId) {
        BlogArticle article = getOrThrow(id);
        BlogArticleVersion version = versionService.requireVersionForAdmin(id, versionId);
        applyVersion(article, version);
        articleMapper.updateById(article);
        saveTags(id, versionService.parseTagIds(version.getTagIds()));
        versionService.record(article, currentEditorId(), "回滚到 v" + version.getVersionNo());
        searchIndexService.syncArticleAfterCommit(id);
        return toVO(article, true);
    }

    @Transactional
    public void deleteByUser(Long id, Long userId) {
        BlogArticle article = getOrThrow(id);
        if (!Objects.equals(article.getAuthorId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有作者可以删除文章");
        }
        articleTagMapper.delete(new LambdaQueryWrapper<BlogArticleTag>().eq(BlogArticleTag::getArticleId, id));
        collaboratorMapper.delete(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, id));
        inviteMapper.delete(new LambdaQueryWrapper<BlogArticleInvite>()
                .eq(BlogArticleInvite::getArticleId, id));
        versionService.deleteByArticle(id);
        articleMapper.deleteById(id);
        searchIndexService.removeAfterCommit(SearchContentType.ARTICLE, id);
    }

    // ------------------------------------------------------------------
    // 管理端审核
    // ------------------------------------------------------------------

    public PageResult<ArticleVO> pageReviews(long page, long pageSize, String keyword, Integer reviewStatus) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getReviewStatus, reviewStatus == null ? 1 : reviewStatus)
                .orderByDesc(BlogArticle::getUpdateTime)
                .orderByDesc(BlogArticle::getId);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogArticle::getTitle, keyword.trim());
        }
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(article -> toVO(article, true)).toList(),
                result.getTotal(), page, pageSize);
    }

    @Transactional
    public ArticleVO review(Long id, boolean pass, String remark, Long reviewerId) {
        BlogArticle article = getOrThrow(id);
        if (article.getReviewStatus() == null || article.getReviewStatus() != 1) {
            throw new BusinessException("该文章不在待审核状态");
        }
        boolean wasPublic = isPublic(article);
        LocalDateTime now = LocalDateTime.now();
        String reviewRemark = remark == null ? "" : remark.trim();
        LocalDateTime scheduled = article.getScheduledPublishTime();
        boolean scheduledFuture = pass && scheduled != null && scheduled.isAfter(now);
        article.setReviewStatus(pass ? 2 : 3);
        article.setReviewRemark(reviewRemark);
        article.setReviewerId(reviewerId);
        article.setReviewTime(now);
        if (pass) {
            if (scheduledFuture) {
                article.setStatus(3);
                article.setScheduledPublishTime(scheduled);
            } else {
                article.setStatus(1);
                article.setScheduledPublishTime(null);
                if (article.getPublishTime() == null) {
                    article.setPublishTime(now);
                }
                if (!wasPublic && !StringUtils.hasText(article.getPublishLocation())) {
                    article.setPublishLocation(userLocationService.resolve(article.getAuthorId()));
                }
            }
        } else {
            article.setStatus(0);
            article.setScheduledPublishTime(null);
        }
        articleMapper.updateById(article);
        searchIndexService.syncArticleAfterCommit(id);
        if (!wasPublic && isPublic(article)) {
            publishArticlePublished(article);
        }

        String title = pass ? "文章审核通过" : "文章审核未通过";
        String content;
        if (!pass) {
            content = "文章《" + article.getTitle() + "》未通过审核"
                    + (reviewRemark.isEmpty() ? "" : "：" + reviewRemark);
        } else if (scheduledFuture) {
            content = "文章《" + article.getTitle() + "》已通过审核，将于 "
                    + scheduled.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    + " 自动发布";
        } else {
            content = "文章《" + article.getTitle() + "》已通过审核并发布";
        }
        String link = pass && !scheduledFuture
                ? "/journal/" + article.getSlug()
                : "/studio/edit/" + article.getId();
        Set<Long> recipients = new LinkedHashSet<>();
        if (article.getAuthorId() != null) {
            recipients.add(article.getAuthorId());
        }
        recipients.addAll(collaboratorMapper.selectUserIdsByArticleId(article.getId()));
        recipients.remove(null);
        if (!recipients.isEmpty()) {
            // 作者与所有共创者都应收到审核结果
            notificationService.createBatch(recipients, "ARTICLE_REVIEW", title, content,
                    "ARTICLE", article.getId(), link);
        }
        return toVO(article, true, reviewerId);
    }

    private void validateScheduledPublish(LocalDateTime scheduled) {
        if (scheduled == null || !scheduled.isAfter(LocalDateTime.now())) {
            throw new BusinessException("预约发布时间需晚于当前时间");
        }
    }

    /**
     * 用户提交文章审核后通知管理端。
     */
    private void notifyArticlePending(BlogArticle article, Long submitterId) {
        SysUser submitter = submitterId == null ? null : userMapper.selectById(submitterId);
        String submitterName = "用户";
        if (submitter != null) {
            submitterName = StringUtils.hasText(submitter.getNickname())
                    ? submitter.getNickname() : submitter.getUsername();
        }
        String noticeContent = "用户「" + submitterName + "」提交了文章《" + article.getTitle() + "》，等待审核";
        adminNotificationService.notifyAdmins("ARTICLE_REVIEW", "文章待审核", noticeContent,
                "ARTICLE", article.getId(), "/content/reviews");
        // 站内通知之后再异步发送一封管理员审核邮件，事务提交后投递避免通知到未落库的数据
        AdminReviewMailEvent mailEvent = new AdminReviewMailEvent("ARTICLE_REVIEW", "文章待审核",
                noticeContent, "/content/reviews");
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    adminReviewMailEventPublisher.publish(mailEvent);
                }
            });
        } else {
            adminReviewMailEventPublisher.publish(mailEvent);
        }
    }

    private String articleRemark(BlogArticle article) {
        if (article.getStatus() != null && article.getStatus() == 1) {
            return "发布文章";
        }
        if (article.getStatus() != null && article.getStatus() == 3) {
            return "预约发布";
        }
        return "创建草稿";
    }

    private Long currentEditorId() {
        try {
            return StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void applyVersion(BlogArticle article, BlogArticleVersion version) {
        article.setTitle(version.getTitle());
        article.setSubtitle(version.getSubtitle());
        if (StringUtils.hasText(version.getSlug())) {
            article.setSlug(version.getSlug());
        }
        ensureSlugUnique(article.getSlug(), article.getId());
        article.setCover(version.getCover());
        article.setSummary(version.getSummary());
        article.setContent(version.getContent());
        Long categoryId = version.getCategoryId();
        if (categoryId != null) {
            BlogCategory category = categoryMapper.selectById(categoryId);
            if (category == null || !"ARTICLE".equals(category.getType())) {
                categoryId = null;
            }
        }
        article.setCategoryId(categoryId);
        article.setIsTop(version.getIsTop() == null ? 0 : version.getIsTop());
        article.setIsRecommend(version.getIsRecommend() == null ? 0 : version.getIsRecommend());
        article.setSeoTitle(version.getSeoTitle());
        article.setSeoDescription(version.getSeoDescription());
        article.setSeoKeywords(version.getSeoKeywords());
    }

    private void saveOwner(Long articleId, Long userId) {
        BlogArticleCollaborator owner = new BlogArticleCollaborator();
        owner.setArticleId(articleId);
        owner.setUserId(userId);
        owner.setRole("OWNER");
        collaboratorMapper.insert(owner);
    }

    private void requireReadable(BlogArticle article, Long userId) {
        if (Objects.equals(article.getAuthorId(), userId)) {
            return;
        }
        boolean collaborator = collaboratorMapper.exists(new LambdaQueryWrapper<BlogArticleCollaborator>()
                .eq(BlogArticleCollaborator::getArticleId, article.getId())
                .eq(BlogArticleCollaborator::getUserId, userId));
        if (!collaborator) {
            throw new BusinessException(ResultCode.FORBIDDEN, "你不是该文章的作者或协作者");
        }
    }

    private boolean isPublic(BlogArticle article) {
        return article.getStatus() != null && article.getStatus() == 1
                && article.getReviewStatus() != null && article.getReviewStatus() == 2;
    }

    private void publishArticlePublished(BlogArticle article) {
        eventPublisher.publishEvent(new ArticlePublishedEvent(article.getId(), article.getTitle(),
                article.getSlug(), article.getSummary(), article.getPublishTime()));
    }

    private void increaseViewCount(Long id) {
        articleMapper.incrementViewCount(id);
    }

    /**
     * 相关文章推荐：同分类或共享标签优先，不足时由热门 / 最新文章补足。
     */
    public List<ArticleVO> relatedArticles(Long id, int limit) {
        BlogArticle current = getOrThrow(id);
        int safeLimit = Math.max(1, Math.min(12, limit));
        List<Long> tagIds = articleTagMapper.selectTagsByArticleId(id).stream()
                .map(BlogTag::getId)
                .toList();
        LinkedHashSet<Long> relatedIds = new LinkedHashSet<>();
        for (Long tagId : tagIds) {
            relatedIds.addAll(articleTagMapper.selectArticleIdsByTagId(tagId));
        }
        relatedIds.remove(id);
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .ne(BlogArticle::getId, id);
        if (current.getCategoryId() != null || !relatedIds.isEmpty()) {
            wrapper.and(w -> {
                boolean added = false;
                if (current.getCategoryId() != null) {
                    w.eq(BlogArticle::getCategoryId, current.getCategoryId());
                    added = true;
                }
                if (!relatedIds.isEmpty()) {
                    if (added) {
                        w.or();
                    }
                    w.in(BlogArticle::getId, relatedIds);
                }
            });
        }
        wrapper.orderByDesc(BlogArticle::getIsRecommend)
                .orderByDesc(BlogArticle::getViewCount)
                .orderByDesc(BlogArticle::getPublishTime)
                .last("LIMIT " + safeLimit);
        return articleMapper.selectList(wrapper).stream()
                .map(article -> toVO(article, false))
                .toList();
    }

    /**
     * 文章上一篇 / 下一篇导航：在已发布文章中按 (publishTime, id) 排序取相邻两篇。
     * prev 为更早发布的一篇，next 为更晚发布的一篇，不存在时为 null。
     */
    public AdjacentArticlesVO adjacentArticles(Long id) {
        BlogArticle current = getOrThrow(id);
        AdjacentArticlesVO vo = new AdjacentArticlesVO();
        LocalDateTime publishTime = current.getPublishTime();
        if (publishTime == null) {
            // 未发布（无发布时间）的文章没有可比较的基准，直接返回空导航
            return vo;
        }
        Long currentId = current.getId();
        BlogArticle prev = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .ne(BlogArticle::getId, currentId)
                .and(w -> w.lt(BlogArticle::getPublishTime, publishTime)
                        .or(n -> n.eq(BlogArticle::getPublishTime, publishTime)
                                .lt(BlogArticle::getId, currentId)))
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId)
                .last("LIMIT 1"));
        BlogArticle next = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .ne(BlogArticle::getId, currentId)
                .and(w -> w.gt(BlogArticle::getPublishTime, publishTime)
                        .or(n -> n.eq(BlogArticle::getPublishTime, publishTime)
                                .gt(BlogArticle::getId, currentId)))
                .orderByAsc(BlogArticle::getPublishTime)
                .orderByAsc(BlogArticle::getId)
                .last("LIMIT 1"));
        vo.setPrev(prev == null ? null : toVO(prev, false));
        vo.setNext(next == null ? null : toVO(next, false));
        return vo;
    }

    /**
     * 热门文章排行：综合阅读、点赞、收藏、评论与阅读时长。
     */
    public List<ArticleVO> hotArticles(int limit) {
        int safeLimit = Math.max(1, Math.min(20, limit));
        List<BlogArticle> list = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .last("ORDER BY (view_count + like_count * 5 + favorite_count * 8 + comment_count * 10 + read_count * 3) DESC, publish_time DESC LIMIT " + safeLimit));
        return list.stream().map(article -> toVO(article, false)).toList();
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        if (!"ARTICLE".equals(category.getType())) {
            throw new BusinessException("请选择文章分类");
        }
    }

    private void applyRequest(BlogArticle article, ArticleRequest request) {
        article.setTitle(request.getTitle().trim());
        article.setSubtitle(request.getSubtitle() == null ? "" : request.getSubtitle());
        article.setCover(request.getCover() == null ? "" : request.getCover());
        article.setSummary(request.getSummary() == null ? "" : request.getSummary());
        article.setContent(request.getContent() == null ? "" : request.getContent());
        article.setCategoryId(request.getCategoryId());
        // 专栏可为空（不属于任何专栏），专栏内排序默认 0
        article.setSeriesId(request.getSeriesId());
        article.setSeriesSort(request.getSeriesSort() == null ? 0 : request.getSeriesSort());
        article.setIsTop(request.getIsTop() == null ? 0 : request.getIsTop());
        article.setIsRecommend(request.getIsRecommend() == null ? 0 : request.getIsRecommend());
        article.setSeoTitle(request.getSeoTitle() == null ? "" : request.getSeoTitle());
        article.setSeoDescription(request.getSeoDescription() == null ? "" : request.getSeoDescription());
        article.setSeoKeywords(request.getSeoKeywords() == null ? "" : request.getSeoKeywords());
        if (request.getStatus() != null) {
            article.setStatus(request.getStatus());
        }
        if (article.getId() == null) {
            article.setSlug(SlugUtils.resolve(request.getSlug(), "post"));
        } else if (StringUtils.hasText(request.getSlug())) {
            article.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(article.getSlug(), article.getId());
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogArticle::getId, excludeId);
        }
        if (articleMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "文章 Slug 已存在");
        }
    }

    private void saveTags(Long articleId, List<Long> tagIds) {
        articleTagMapper.delete(new LambdaQueryWrapper<BlogArticleTag>()
                .eq(BlogArticleTag::getArticleId, articleId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        tagIds.stream().filter(Objects::nonNull).distinct().forEach(tagId -> {
            if (tagMapper.selectById(tagId) == null) {
                return;
            }
            BlogArticleTag relation = new BlogArticleTag();
            relation.setArticleId(articleId);
            relation.setTagId(tagId);
            articleTagMapper.insert(relation);
        });
    }

    private BlogArticle getOrThrow(Long id) {
        BlogArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private ArticleVO publicVO(BlogArticle article, boolean includeContent) {
        ArticleVO vo = toVO(article, includeContent);
        // 公开接口不返回审核内部信息
        vo.setReviewStatus(null);
        vo.setReviewRemark(null);
        vo.setReviewerId(null);
        vo.setReviewTime(null);
        return vo;
    }

    private ArticleVO toVO(BlogArticle article, boolean includeContent) {
        return toVO(article, includeContent, null);
    }

    private ArticleVO toVO(BlogArticle article, boolean includeContent, Long currentUserId) {
        ArticleVO vo = new ArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setSubtitle(article.getSubtitle());
        vo.setSlug(article.getSlug());
        vo.setCover(article.getCover());
        vo.setSummary(article.getSummary());
        vo.setContent(includeContent ? article.getContent() : null);
        vo.setCategoryId(article.getCategoryId());
        if (article.getCategoryId() != null) {
            BlogCategory category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
                vo.setCategorySlug(category.getSlug());
            }
        }
        vo.setSeriesId(article.getSeriesId());
        vo.setSeriesSort(article.getSeriesSort());
        if (article.getSeriesId() != null) {
            BlogSeries series = seriesMapper.selectById(article.getSeriesId());
            if (series != null) {
                // 专栏已被删除时忽略即可，仅返回文章本身的专栏 ID
                vo.setSeriesTitle(series.getTitle());
                vo.setSeriesSlug(series.getSlug());
            }
        }
        vo.setTags(articleTagMapper.selectTagsByArticleId(article.getId()).stream().map(this::toTagVO).toList());
        if (article.getAuthorId() != null) {
            SysUser author = userMapper.selectById(article.getAuthorId());
            if (author != null) {
                vo.setAuthorId(author.getId());
                vo.setAuthorNickname(author.getNickname());
                vo.setAuthorAvatar(author.getAvatar());
                vo.setAuthorUsername(author.getUsername());
            }
        }
        String location = article.getPublishLocation();
        if (!StringUtils.hasText(location)) {
            // 历史文章还没有存发布属地，先按作者当前属地兜底展示
            location = userLocationService.resolve(article.getAuthorId());
        }
        vo.setLocation(location);
        vo.setStatus(article.getStatus());
        vo.setReviewStatus(article.getReviewStatus());
        vo.setReviewRemark(article.getReviewRemark());
        vo.setReviewerId(article.getReviewerId());
        vo.setReviewTime(article.getReviewTime());
        vo.setCollaboratorCount(collaboratorMapper.selectCount(
                new LambdaQueryWrapper<BlogArticleCollaborator>()
                        .eq(BlogArticleCollaborator::getArticleId, article.getId())
                        .ne(BlogArticleCollaborator::getRole, "OWNER")));
        if (currentUserId != null) {
            if (Objects.equals(article.getAuthorId(), currentUserId)) {
                vo.setMyRole("OWNER");
            } else {
                BlogArticleCollaborator collaborator = collaboratorMapper.selectOne(
                        new LambdaQueryWrapper<BlogArticleCollaborator>()
                                .eq(BlogArticleCollaborator::getArticleId, article.getId())
                                .eq(BlogArticleCollaborator::getUserId, currentUserId)
                                .last("LIMIT 1"));
                vo.setMyRole(collaborator == null ? null : collaborator.getRole());
            }
        }
        vo.setIsTop(article.getIsTop());
        vo.setIsRecommend(article.getIsRecommend());
        vo.setViewCount(article.getViewCount());
        vo.setLikeCount(article.getLikeCount());
        vo.setFavoriteCount(article.getFavoriteCount());
        vo.setCommentCount(article.getCommentCount());
        long readCount = article.getReadCount() == null ? 0L : article.getReadCount();
        long totalReadSeconds = article.getTotalReadSeconds() == null ? 0L : article.getTotalReadSeconds();
        long completeReadCount = article.getCompleteReadCount() == null ? 0L : article.getCompleteReadCount();
        vo.setReadCount(readCount);
        vo.setTotalReadSeconds(totalReadSeconds);
        vo.setCompleteReadCount(completeReadCount);
        vo.setAvgReadSeconds(readCount > 0 ? (double) totalReadSeconds / readCount : 0D);
        vo.setCompletionRate(readCount > 0 ? completeReadCount * 100D / readCount : 0D);
        vo.setSeoTitle(article.getSeoTitle());
        vo.setSeoDescription(article.getSeoDescription());
        vo.setSeoKeywords(article.getSeoKeywords());
        vo.setPublishTime(article.getPublishTime());
        vo.setScheduledPublishTime(article.getScheduledPublishTime());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
        return vo;
    }

    private TagVO toTagVO(BlogTag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setSlug(tag.getSlug());
        return vo;
    }
}
