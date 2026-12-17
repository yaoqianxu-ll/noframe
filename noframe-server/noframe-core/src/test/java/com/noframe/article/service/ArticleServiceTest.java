package com.noframe.article.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.event.ArticlePublishedEvent;
import com.noframe.article.entity.BlogArticleCollaborator;
import com.noframe.article.entity.BlogArticleTag;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleInviteMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.notification.service.NotificationService;
import com.noframe.search.service.SearchIndexService;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.service.UserLocationService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户文章审核逻辑测试。
 */
@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogArticleTagMapper articleTagMapper;
    @Mock
    private BlogTagMapper tagMapper;
    @Mock
    private BlogCategoryMapper categoryMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private BlogArticleCollaboratorMapper collaboratorMapper;
    @Mock
    private BlogArticleInviteMapper inviteMapper;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AdminNotificationService adminNotificationService;
    @Mock
    private SearchIndexService searchIndexService;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Mock
    private UserLocationService userLocationService;
    @Mock
    private ArticleVersionService versionService;
    @Mock
    private BlogSeriesMapper seriesMapper;
    @Mock
    private AdminReviewMailEventPublisher adminReviewMailEventPublisher;

    private ArticleService service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogArticle.class);
        TableInfoHelper.initTableInfo(assistant, BlogArticleCollaborator.class);
        TableInfoHelper.initTableInfo(assistant, BlogArticleTag.class);
    }

    @BeforeEach
    void setUp() {
        service = new ArticleService(articleMapper, articleTagMapper, tagMapper, categoryMapper,
                userMapper, collaboratorMapper, inviteMapper, notificationService, adminNotificationService,
                searchIndexService, eventPublisher, userLocationService, versionService,
                seriesMapper, adminReviewMailEventPublisher);
    }

    @Test
    void publicDetailShouldRejectPendingReviewArticle() {
        BlogArticle article = new BlogArticle();
        article.setId(1L);
        article.setStatus(1);
        article.setReviewStatus(1);
        when(articleMapper.selectById(1L)).thenReturn(article);

        assertThrows(BusinessException.class, () -> service.publicDetailById(1L));
        verify(articleMapper, never()).incrementViewCount(any());
    }

    @Test
    void reviewPassShouldPublishAndNotifyAuthor() {
        BlogArticle article = new BlogArticle();
        article.setId(2L);
        article.setAuthorId(9L);
        article.setTitle("待审核文章");
        article.setSlug("pending-post");
        article.setStatus(0);
        article.setReviewStatus(1);
        when(articleMapper.selectById(2L)).thenReturn(article);

        service.review(2L, true, "内容不错", 99L);

        ArgumentCaptor<BlogArticle> captor = ArgumentCaptor.forClass(BlogArticle.class);
        verify(articleMapper).updateById(captor.capture());
        BlogArticle updated = captor.getValue();
        assertEquals(2, updated.getReviewStatus());
        assertEquals(1, updated.getStatus());
        assertEquals(99L, updated.getReviewerId());
        assertNotNull(updated.getPublishTime());
        assertEquals("内容不错", updated.getReviewRemark());
        verify(notificationService).createBatch(argThat(ids -> ids.contains(9L)),
                eq("ARTICLE_REVIEW"), eq("文章审核通过"),
                contains("待审核文章"), eq("ARTICLE"), eq(2L), eq("/journal/pending-post"));
        verify(eventPublisher).publishEvent(any(ArticlePublishedEvent.class));
    }

    @Test
    void reviewPassShouldStorePublishLocation() {
        BlogArticle article = new BlogArticle();
        article.setId(4L);
        article.setAuthorId(9L);
        article.setTitle("待发布文章");
        article.setSlug("pending-location");
        article.setStatus(0);
        article.setReviewStatus(1);
        when(articleMapper.selectById(4L)).thenReturn(article);
        when(userLocationService.resolve(9L)).thenReturn("江西");

        service.review(4L, true, "通过", 99L);

        ArgumentCaptor<BlogArticle> captor = ArgumentCaptor.forClass(BlogArticle.class);
        verify(articleMapper).updateById(captor.capture());
        assertEquals("江西", captor.getValue().getPublishLocation());
    }

    @Test
    void reviewRejectShouldKeepDraftAndWriteRemark() {
        BlogArticle article = new BlogArticle();
        article.setId(3L);
        article.setAuthorId(9L);
        article.setTitle("不合格文章");
        article.setStatus(0);
        article.setReviewStatus(1);
        when(articleMapper.selectById(3L)).thenReturn(article);

        service.review(3L, false, "请补充来源", 99L);

        ArgumentCaptor<BlogArticle> captor = ArgumentCaptor.forClass(BlogArticle.class);
        verify(articleMapper).updateById(captor.capture());
        assertEquals(3, captor.getValue().getReviewStatus());
        assertEquals(0, captor.getValue().getStatus());
        assertEquals("请补充来源", captor.getValue().getReviewRemark());
        verify(notificationService).createBatch(argThat(ids -> ids.contains(9L)),
                eq("ARTICLE_REVIEW"), eq("文章审核未通过"),
                contains("请补充来源"), eq("ARTICLE"), eq(3L), eq("/studio/edit/3"));
    }

    @Test
    void createByUserShouldSubmitReviewAndRegisterOwner() {
        ArticleRequest request = new ArticleRequest();
        request.setTitle("用户文章");
        request.setStatus(1);
        doAnswer(invocation -> {
            BlogArticle article = invocation.getArgument(0);
            article.setId(5L);
            article.setCreateTime(LocalDateTime.now());
            return 1;
        }).when(articleMapper).insert(any(BlogArticle.class));

        service.createByUser(request, 7L);

        ArgumentCaptor<BlogArticle> articleCaptor = ArgumentCaptor.forClass(BlogArticle.class);
        verify(articleMapper).insert(articleCaptor.capture());
        assertEquals(0, articleCaptor.getValue().getStatus());
        assertEquals(1, articleCaptor.getValue().getReviewStatus());
        assertEquals(7L, articleCaptor.getValue().getAuthorId());

        ArgumentCaptor<BlogArticleCollaborator> collaboratorCaptor =
                ArgumentCaptor.forClass(BlogArticleCollaborator.class);
        verify(collaboratorMapper).insert(collaboratorCaptor.capture());
        assertEquals(5L, collaboratorCaptor.getValue().getArticleId());
        assertEquals(7L, collaboratorCaptor.getValue().getUserId());
        assertEquals("OWNER", collaboratorCaptor.getValue().getRole());
    }

    @Test
    void reviewPassWithFutureScheduleShouldWaitForScheduledPublish() {
        BlogArticle article = new BlogArticle();
        article.setId(6L);
        article.setAuthorId(9L);
        article.setTitle("预约文章");
        article.setSlug("scheduled-post");
        article.setStatus(0);
        article.setReviewStatus(1);
        article.setScheduledPublishTime(LocalDateTime.now().plusDays(1));
        when(articleMapper.selectById(6L)).thenReturn(article);

        service.review(6L, true, "通过", 99L);

        ArgumentCaptor<BlogArticle> captor = ArgumentCaptor.forClass(BlogArticle.class);
        verify(articleMapper).updateById(captor.capture());
        BlogArticle updated = captor.getValue();
        assertEquals(3, updated.getStatus());
        assertEquals(2, updated.getReviewStatus());
        assertEquals(null, updated.getPublishTime());
        verify(eventPublisher, never()).publishEvent(any(ArticlePublishedEvent.class));
        verify(notificationService).createBatch(argThat(ids -> ids.contains(9L)),
                eq("ARTICLE_REVIEW"), eq("文章审核通过"),
                contains("自动发布"), eq("ARTICLE"), eq(6L), eq("/studio/edit/6"));
    }

    @Test
    void publishDueArticlesShouldPublishAndNotify() {
        BlogArticle due = new BlogArticle();
        due.setId(8L);
        due.setAuthorId(9L);
        due.setTitle("到期文章");
        due.setSlug("due-post");
        due.setStatus(3);
        due.setScheduledPublishTime(LocalDateTime.now().minusMinutes(1));
        due.setPublishLocation("江西");
        when(articleMapper.selectList(any())).thenReturn(java.util.List.of(due));
        when(articleMapper.update(isNull(), any())).thenReturn(1);

        int count = service.publishDueArticles();

        assertEquals(1, count);
        verify(searchIndexService).syncArticleAfterCommit(8L);
        verify(eventPublisher).publishEvent(any(ArticlePublishedEvent.class));
    }
}
