package com.noframe.interaction.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.service.ArticleService;
import com.noframe.common.exception.BusinessException;
import com.noframe.interaction.entity.BlogFavorite;
import com.noframe.interaction.entity.BlogLike;
import com.noframe.interaction.mapper.BlogFavoriteMapper;
import com.noframe.interaction.mapper.BlogLikeMapper;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 点赞 / 收藏业务测试。
 */
@ExtendWith(MockitoExtension.class)
class InteractionServiceTest {

    @Mock
    private BlogLikeMapper likeMapper;
    @Mock
    private BlogFavoriteMapper favoriteMapper;
    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogArticleCollaboratorMapper collaboratorMapper;
    @Mock
    private ArticleService articleService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SysUserMapper userMapper;

    private InteractionService service;
    private BlogArticle article;

    @BeforeEach
    void setUp() {
        service = new InteractionService(likeMapper, favoriteMapper, articleMapper, collaboratorMapper,
                articleService, notificationService, userMapper);
        lenient().when(collaboratorMapper.selectUserIdsByArticleId(any())).thenReturn(List.of());
        article = new BlogArticle();
        article.setId(1L);
        article.setStatus(1);
        article.setLikeCount(10L);
        article.setFavoriteCount(5L);
        article.setCommentCount(3L);
    }

    @Test
    void likeShouldInsertAndIncrementCount() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        when(likeMapper.exists(any(Wrapper.class))).thenReturn(false);
        when(likeMapper.insert(any(BlogLike.class))).thenReturn(1);

        service.like(1L, 2L);

        verify(likeMapper).insert(any(BlogLike.class));
        verify(articleMapper).changeLikeCount(1L, 1);
    }

    @Test
    void likeShouldBeIdempotent() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        when(likeMapper.exists(any(Wrapper.class))).thenReturn(true);

        service.like(1L, 2L);

        verify(likeMapper, never()).insert(any(BlogLike.class));
        verify(articleMapper, never()).changeLikeCount(any(), any(Integer.class));
    }

    @Test
    void unlikeShouldDecrementOnlyWhenDeleted() {
        when(likeMapper.delete(any(Wrapper.class))).thenReturn(1);

        service.unlike(1L, 2L);

        verify(articleMapper).changeLikeCount(1L, -1);
    }

    @Test
    void favoriteShouldRejectUnpublishedArticle() {
        article.setStatus(0);
        when(articleMapper.selectById(1L)).thenReturn(article);

        assertThrows(BusinessException.class, () -> service.favorite(1L, 2L));
        verify(favoriteMapper, never()).insert(any(BlogFavorite.class));
    }

    @Test
    void interactionShouldReturnUserFlags() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        when(likeMapper.exists(any(Wrapper.class))).thenReturn(true);
        when(favoriteMapper.exists(any(Wrapper.class))).thenReturn(false);

        var result = service.getInteraction(1L, 2L);

        assertTrue(result.isLiked());
        assertFalse(result.isFavorited());
        assertTrue(result.getLikeCount() == 10L);
        verify(likeMapper).exists(any(Wrapper.class));
        verify(favoriteMapper).exists(any(Wrapper.class));
    }
}
