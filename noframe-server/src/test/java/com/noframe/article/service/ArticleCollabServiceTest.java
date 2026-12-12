package com.noframe.article.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleCollaborator;
import com.noframe.article.entity.BlogArticleInvite;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleInviteMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.vo.ArticleInviteVO;
import com.noframe.article.vo.ArticleVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 文章协作邀请码测试。
 */
@ExtendWith(MockitoExtension.class)
class ArticleCollabServiceTest {

    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogArticleCollaboratorMapper collaboratorMapper;
    @Mock
    private BlogArticleInviteMapper inviteMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private ArticleService articleService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private ArticleCollabService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogArticle.class);
        TableInfoHelper.initTableInfo(assistant, BlogArticleCollaborator.class);
        TableInfoHelper.initTableInfo(assistant, BlogArticleInvite.class);
    }

    @BeforeEach
    void setUp() {
        service = new ArticleCollabService(articleMapper, collaboratorMapper, inviteMapper, userMapper,
                articleService, notificationService, redisTemplate);
    }

    @Test
    void generateShouldRejectNonOwner() {
        BlogArticle article = article(5L, 7L);
        when(articleMapper.selectById(5L)).thenReturn(article);

        assertThrows(BusinessException.class, () -> service.generate(5L, 8L));
        verify(inviteMapper, never()).insert(any(BlogArticleInvite.class));
    }

    @Test
    void generateShouldCreateSixDigitCodeAndCacheIt() {
        BlogArticle article = article(5L, 7L);
        when(articleMapper.selectById(5L)).thenReturn(article);
        when(inviteMapper.exists(any())).thenReturn(false);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(inviteMapper.insert(any(BlogArticleInvite.class))).thenAnswer(invocation -> {
            BlogArticleInvite invite = invocation.getArgument(0);
            invite.setId(30L);
            invite.setCreateTime(LocalDateTime.now());
            return 1;
        });

        ArticleInviteVO result = service.generate(5L, 7L);

        assertTrue(result.getCode().matches("\\d{6}"));
        assertEquals(20, result.getMaxUses());
        verify(valueOperations).set(eq("noframe:article:invite:" + result.getCode()), eq("5"), eq(Duration.ofDays(7)));
    }

    @Test
    void joinShouldRejectExpiredCode() {
        BlogArticleInvite invite = new BlogArticleInvite();
        invite.setId(31L);
        invite.setArticleId(5L);
        invite.setCode("123456");
        invite.setStatus(1);
        invite.setUsedCount(0);
        invite.setMaxUses(20);
        invite.setExpiresTime(LocalDateTime.now().minusMinutes(1));
        when(inviteMapper.selectOne(any())).thenReturn(invite);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);

        assertThrows(BusinessException.class, () -> service.join("123456", 2L));
        verify(collaboratorMapper, never()).insert(any(BlogArticleCollaborator.class));
    }

    @Test
    void joinShouldAddEditorAndNotifyOwner() {
        BlogArticle inviteArticle = article(5L, 7L);
        BlogArticleInvite invite = new BlogArticleInvite();
        invite.setId(32L);
        invite.setArticleId(5L);
        invite.setCode("654321");
        invite.setStatus(1);
        invite.setUsedCount(1);
        invite.setMaxUses(20);
        invite.setExpiresTime(LocalDateTime.now().plusDays(1));
        when(inviteMapper.selectOne(any())).thenReturn(invite);
        when(articleMapper.selectById(5L)).thenReturn(inviteArticle);
        when(collaboratorMapper.exists(any())).thenReturn(false);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(inviteMapper.update(eq(null), any())).thenReturn(1);
        SysUser user = new SysUser();
        user.setId(2L);
        user.setNickname("协作者");
        when(userMapper.selectById(2L)).thenReturn(user);
        ArticleVO detail = new ArticleVO();
        detail.setId(5L);
        detail.setMyRole("EDITOR");
        when(articleService.detailForUser(5L, 2L)).thenReturn(detail);

        ArticleVO result = service.join("654321", 2L);

        assertEquals("EDITOR", result.getMyRole());
        ArgumentCaptor<BlogArticleCollaborator> captor = ArgumentCaptor.forClass(BlogArticleCollaborator.class);
        verify(collaboratorMapper).insert(captor.capture());
        assertEquals(5L, captor.getValue().getArticleId());
        assertEquals(2L, captor.getValue().getUserId());
        assertEquals("EDITOR", captor.getValue().getRole());
        verify(notificationService).createBatch(argThat(ids -> ids.contains(7L)),
                eq("ARTICLE_COLLAB"), eq("新的文章协作者"),
                contains("协作者"), eq("ARTICLE"), eq(5L), eq("/studio/edit/5"));
    }

    private BlogArticle article(Long id, Long authorId) {
        BlogArticle article = new BlogArticle();
        article.setId(id);
        article.setAuthorId(authorId);
        article.setTitle("协作文章");
        article.setSlug("collab-post");
        article.setStatus(0);
        article.setReviewStatus(0);
        return article;
    }
}
