package com.noframe.comment.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleCollaboratorMapper;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.comment.dto.CreateCommentRequest;
import com.noframe.comment.entity.BlogComment;
import com.noframe.comment.mapper.BlogCommentMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.notification.mq.AdminReviewMailEventPublisher;
import com.noframe.notification.mq.UserMailEventPublisher;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.notification.service.NotificationService;
import com.noframe.user.mapper.SysUserMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 评论审核与回复逻辑测试。
 */
@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private BlogCommentMapper commentMapper;
    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogArticleCollaboratorMapper collaboratorMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AdminNotificationService adminNotificationService;
    @Mock
    private AdminReviewMailEventPublisher adminReviewMailEventPublisher;
    @Mock
    private UserMailEventPublisher userMailEventPublisher;

    private CommentService service;
    private BlogArticle article;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogComment.class);
    }

    @BeforeEach
    void setUp() {
        service = new CommentService(commentMapper, articleMapper, collaboratorMapper, userMapper,
                notificationService, adminNotificationService, adminReviewMailEventPublisher,
                userMailEventPublisher);
        lenient().when(collaboratorMapper.selectUserIdsByArticleId(any())).thenReturn(List.of());
        article = new BlogArticle();
        article.setId(1L);
        article.setStatus(1);
    }

    @Test
    void createShouldStorePendingRootComment() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        CreateCommentRequest request = new CreateCommentRequest();
        request.setArticleId(1L);
        request.setContent("  测试评论  ");

        service.create(2L, request);

        ArgumentCaptor<BlogComment> captor = ArgumentCaptor.forClass(BlogComment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        assertEquals(0L, captor.getValue().getParentId());
        assertEquals("测试评论", captor.getValue().getContent());
    }

    @Test
    void replyShouldResolveRootIdFromParent() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        BlogComment parent = new BlogComment();
        parent.setId(5L);
        parent.setArticleId(1L);
        parent.setStatus(1);
        parent.setRootId(0L);
        when(commentMapper.selectById(5L)).thenReturn(parent);

        CreateCommentRequest request = new CreateCommentRequest();
        request.setArticleId(1L);
        request.setContent("回复内容");
        request.setParentId(5L);

        service.create(2L, request);

        ArgumentCaptor<BlogComment> captor = ArgumentCaptor.forClass(BlogComment.class);
        verify(commentMapper).insert(captor.capture());
        assertEquals(5L, captor.getValue().getParentId());
        assertEquals(5L, captor.getValue().getRootId());
    }

    @Test
    void replyToPendingCommentShouldFail() {
        when(articleMapper.selectById(1L)).thenReturn(article);
        BlogComment parent = new BlogComment();
        parent.setId(5L);
        parent.setArticleId(1L);
        parent.setStatus(0);
        when(commentMapper.selectById(5L)).thenReturn(parent);

        CreateCommentRequest request = new CreateCommentRequest();
        request.setArticleId(1L);
        request.setContent("回复");
        request.setParentId(5L);

        assertThrows(BusinessException.class, () -> service.create(2L, request));
    }

    @Test
    void approveShouldIncrementArticleCommentCount() {
        BlogComment comment = new BlogComment();
        comment.setId(9L);
        comment.setArticleId(1L);
        comment.setStatus(0);
        when(commentMapper.selectById(9L)).thenReturn(comment);
        when(commentMapper.update(any(), any(Wrapper.class))).thenReturn(1);

        service.updateStatus(9L, 1);

        verify(articleMapper).changeCommentCount(1L, 1);
    }
}
