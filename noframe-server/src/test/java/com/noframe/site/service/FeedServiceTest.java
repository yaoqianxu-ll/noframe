package com.noframe.site.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * RSS / Atom 生成测试。
 */
@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private SiteUrlProvider siteUrlProvider;

    private FeedService feedService;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogArticle.class);
    }

    @BeforeEach
    void setUp() {
        when(siteUrlProvider.domain()).thenReturn("https://example.com");
        when(siteUrlProvider.siteName()).thenReturn("NOFRAME");
        when(siteUrlProvider.siteDescription()).thenReturn("A & B lab");
        feedService = new FeedService(articleMapper, siteUrlProvider);
    }

    @Test
    void rssShouldContainEscapedArticle() {
        when(articleMapper.selectList(any())).thenReturn(List.of(article()));
        String xml = feedService.rss();
        assertTrue(xml.contains("<title>A &amp; B</title>"));
        assertTrue(xml.contains("<link>https://example.com/journal/a-b</link>"));
        assertTrue(xml.contains("&lt;hello&gt;"));
        assertTrue(xml.contains("<pubDate>"));
    }

    @Test
    void atomShouldContainEntry() {
        when(articleMapper.selectList(any())).thenReturn(List.of(article()));
        String xml = feedService.atom();
        assertTrue(xml.contains("<entry>"));
        assertTrue(xml.contains("<title>A &amp; B</title>"));
        assertTrue(xml.contains("https://example.com/atom.xml"));
        assertTrue(xml.contains("<published>"));
    }

    @Test
    void rssShouldWorkWithoutArticles() {
        when(articleMapper.selectList(any())).thenReturn(List.of());
        String xml = feedService.rss();
        assertTrue(xml.contains("<channel>"));
        assertTrue(xml.contains("<title>NOFRAME</title>"));
    }

    private BlogArticle article() {
        BlogArticle article = new BlogArticle();
        article.setId(1L);
        article.setTitle("A & B");
        article.setSlug("a-b");
        article.setSummary("<hello>");
        article.setStatus(1);
        article.setReviewStatus(2);
        article.setPublishTime(LocalDateTime.of(2026, 12, 13, 10, 0));
        return article;
    }
}
