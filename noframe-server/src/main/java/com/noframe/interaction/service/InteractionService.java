package com.noframe.interaction.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.service.ArticleService;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.interaction.entity.BlogFavorite;
import com.noframe.interaction.entity.BlogLike;
import com.noframe.interaction.mapper.BlogFavoriteMapper;
import com.noframe.interaction.mapper.BlogLikeMapper;
import com.noframe.interaction.vo.InteractionVO;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 点赞与收藏服务。
 */
@Service
@RequiredArgsConstructor
public class InteractionService {

    private final BlogLikeMapper likeMapper;
    private final BlogFavoriteMapper favoriteMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogArticleCollaboratorMapper collaboratorMapper;
    private final ArticleService articleService;
    private final NotificationService notificationService;
    private final SysUserMapper userMapper;

    @Transactional
    public void like(Long articleId, Long userId) {
        BlogArticle article = ensureArticlePublished(articleId);
        if (likeMapper.exists(new LambdaQueryWrapper<BlogLike>()
                .eq(BlogLike::getArticleId, articleId)
                .eq(BlogLike::getUserId, userId))) {
            return;
        }
        BlogLike like = new BlogLike();
        like.setArticleId(articleId);
        like.setUserId(userId);
        boolean inserted = false;
        try {
            inserted = likeMapper.insert(like) > 0;
        } catch (DuplicateKeyException ignored) {
            // 并发重复点赞，保持幂等
        }
        if (!inserted) {
            return;
        }
        articleMapper.changeLikeCount(articleId, 1);
        notifyArticleLiked(article, userId);
    }

    @Transactional
    public void unlike(Long articleId, Long userId) {
        int deleted = likeMapper.delete(new LambdaQueryWrapper<BlogLike>()
                .eq(BlogLike::getArticleId, articleId)
                .eq(BlogLike::getUserId, userId));
        if (deleted > 0) {
            articleMapper.changeLikeCount(articleId, -1);
        }
    }

    @Transactional
    public void favorite(Long articleId, Long userId) {
        ensureArticlePublished(articleId);
        if (favoriteMapper.exists(new LambdaQueryWrapper<BlogFavorite>()
                .eq(BlogFavorite::getArticleId, articleId)
                .eq(BlogFavorite::getUserId, userId))) {
            return;
        }
        BlogFavorite favorite = new BlogFavorite();
        favorite.setArticleId(articleId);
        favorite.setUserId(userId);
        try {
            favoriteMapper.insert(favorite);
            articleMapper.changeFavoriteCount(articleId, 1);
        } catch (DuplicateKeyException ignored) {
            // 并发重复收藏，保持幂等
        }
    }

    @Transactional
    public void unfavorite(Long articleId, Long userId) {
        int deleted = favoriteMapper.delete(new LambdaQueryWrapper<BlogFavorite>()
                .eq(BlogFavorite::getArticleId, articleId)
                .eq(BlogFavorite::getUserId, userId));
        if (deleted > 0) {
            articleMapper.changeFavoriteCount(articleId, -1);
        }
    }

    public InteractionVO getInteraction(Long articleId, Long userId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        InteractionVO vo = new InteractionVO();
        vo.setLikeCount(article.getLikeCount());
        vo.setFavoriteCount(article.getFavoriteCount());
        vo.setCommentCount(article.getCommentCount());
        if (userId != null) {
            vo.setLiked(likeMapper.exists(new LambdaQueryWrapper<BlogLike>()
                    .eq(BlogLike::getArticleId, articleId)
                    .eq(BlogLike::getUserId, userId)));
            vo.setFavorited(favoriteMapper.exists(new LambdaQueryWrapper<BlogFavorite>()
                    .eq(BlogFavorite::getArticleId, articleId)
                    .eq(BlogFavorite::getUserId, userId)));
        }
        return vo;
    }

    public PageResult<ArticleVO> pageFavorites(Long userId, long page, long pageSize) {
        Page<BlogFavorite> result = favoriteMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<BlogFavorite>()
                        .eq(BlogFavorite::getUserId, userId)
                        .orderByDesc(BlogFavorite::getCreateTime));
        List<Long> articleIds = result.getRecords().stream().map(BlogFavorite::getArticleId).toList();
        if (articleIds.isEmpty()) {
            return PageResult.of(List.of(), result.getTotal(), page, pageSize);
        }
        Map<Long, BlogArticle> articleMap = articleMapper.selectBatchIds(articleIds).stream()
                .collect(Collectors.toMap(BlogArticle::getId, Function.identity()));
        List<ArticleVO> records = new ArrayList<>();
        for (Long articleId : articleIds) {
            BlogArticle article = articleMap.get(articleId);
            if (article != null) {
                records.add(articleService.toSummary(article));
            }
        }
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    private BlogArticle ensureArticlePublished(Long articleId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        return article;
    }

    private void notifyArticleLiked(BlogArticle article, Long actorId) {
        Set<Long> recipients = new LinkedHashSet<>();
        if (article.getAuthorId() != null) {
            recipients.add(article.getAuthorId());
        }
        recipients.addAll(collaboratorMapper.selectUserIdsByArticleId(article.getId()));
        recipients.remove(null);
        recipients.remove(actorId);
        if (recipients.isEmpty()) {
            return;
        }
        String actorNickname = displayName(userMapper.selectById(actorId));
        notificationService.createBatch(recipients, "ARTICLE_LIKE", "文章获得点赞",
                actorNickname + " 点赞了你的文章《" + article.getTitle() + "》",
                "ARTICLE", article.getId(), "/journal/" + article.getSlug());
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
