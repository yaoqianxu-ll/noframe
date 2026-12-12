package com.noframe.search.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.result.PageResult;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.search.entity.SearchDocument;
import com.noframe.search.mapper.SearchDocumentMapper;
import com.noframe.search.vo.SearchResultVO;
import org.dromara.easyes.core.biz.EsPageInfo;
import org.dromara.easyes.core.kernel.Wrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private ObjectProvider<SearchDocumentMapper> mapperProvider;
    @Mock
    private SearchDocumentMapper searchDocumentMapper;
    @Mock
    private SearchDocumentAssembler assembler;
    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogNoteMapper noteMapper;
    @Mock
    private BlogProjectMapper projectMapper;

    private SearchService service;

    @BeforeEach
    void setUp() {
        service = new SearchService(mapperProvider, assembler, articleMapper, noteMapper, projectMapper);
    }

    @Test
    void shouldUseElasticsearchWhenAvailable() {
        SearchDocument document = document("ARTICLE", 1L, "Spring Boot 实战", LocalDateTime.now());
        document.setHighlightTitle("[[H]]Spring[[/H]] Boot 实战");
        when(mapperProvider.getIfAvailable()).thenReturn(searchDocumentMapper);
        when(searchDocumentMapper.pageQuery(any(Wrapper.class), eq(1), eq(10)))
                .thenReturn(EsPageInfo.of(List.of(document)));

        PageResult<SearchResultVO> result = service.search("Spring", null, 1, 10);

        assertEquals(1, result.getTotal());
        assertEquals("[[H]]Spring[[/H]] Boot 实战", result.getRecords().get(0).getHighlightTitle());
        verify(articleMapper, never()).selectPage(any(), any());
    }

    @Test
    void shouldFallbackToDatabaseAndMergeTypesWhenEsFails() {
        when(mapperProvider.getIfAvailable()).thenReturn(searchDocumentMapper);
        when(searchDocumentMapper.pageQuery(any(Wrapper.class), anyInt(), anyInt()))
                .thenThrow(new RuntimeException("es down"));

        BlogArticle article = new BlogArticle();
        article.setId(1L);
        BlogNote note = new BlogNote();
        note.setId(2L);
        BlogProject project = new BlogProject();
        project.setId(3L);
        Page<BlogArticle> articlePage = new Page<>(1, 200);
        articlePage.setRecords(List.of(article));
        articlePage.setTotal(1);
        Page<BlogNote> notePage = new Page<>(1, 200);
        notePage.setRecords(List.of(note));
        notePage.setTotal(1);
        Page<BlogProject> projectPage = new Page<>(1, 200);
        projectPage.setRecords(List.of(project));
        projectPage.setTotal(1);
        when(articleMapper.selectPage(any(), any())).thenReturn(articlePage);
        when(noteMapper.selectPage(any(), any())).thenReturn(notePage);
        when(projectMapper.selectPage(any(), any())).thenReturn(projectPage);
        when(articleMapper.selectCount(any())).thenReturn(1L);
        when(noteMapper.selectCount(any())).thenReturn(1L);
        when(projectMapper.selectCount(any())).thenReturn(1L);

        when(assembler.fromArticle(article)).thenReturn(document("ARTICLE", 1L, "Spring 文章",
                LocalDateTime.of(2026, 1, 1, 0, 0)));
        when(assembler.fromNote(note)).thenReturn(document("NOTE", 2L, "Spring 笔记",
                LocalDateTime.of(2026, 2, 1, 0, 0)));
        when(assembler.fromProject(project)).thenReturn(document("PROJECT", 3L, "Spring 作品",
                LocalDateTime.of(2026, 3, 1, 0, 0)));

        PageResult<SearchResultVO> result = service.search("Spring", "ALL", 1, 10);

        assertEquals(3, result.getTotal());
        assertEquals(List.of("PROJECT", "NOTE", "ARTICLE"),
                result.getRecords().stream().map(SearchResultVO::getType).toList());
        assertEquals("[[H]]Spring[[/H]] 作品", result.getRecords().get(0).getHighlightTitle());
    }

    @Test
    void shouldFilterByTypeInDatabaseFallback() {
        when(mapperProvider.getIfAvailable()).thenReturn(null);
        BlogNote note = new BlogNote();
        note.setId(7L);
        Page<BlogNote> notePage = new Page<>(1, 10);
        notePage.setRecords(List.of(note));
        notePage.setTotal(1);
        when(noteMapper.selectPage(any(), any())).thenReturn(notePage);
        when(assembler.fromNote(note)).thenReturn(document("NOTE", 7L, "Redis 笔记",
                LocalDateTime.now()));

        PageResult<SearchResultVO> result = service.search("Redis", "note", 1, 10);

        assertEquals(1, result.getTotal());
        assertEquals("NOTE", result.getRecords().get(0).getType());
        verify(articleMapper, never()).selectPage(any(), any());
        verify(projectMapper, never()).selectPage(any(), any());
    }

    @Test
    void shouldReturnEmptyForBlankKeyword() {
        PageResult<SearchResultVO> result = service.search("   ", null, 1, 10);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0, result.getTotal());
    }

    private SearchDocument document(String type, Long bizId, String title, LocalDateTime publishTime) {
        SearchDocument document = new SearchDocument();
        document.setType(type);
        document.setBizId(bizId);
        document.setTitle(title);
        document.setSummary("摘要 " + title);
        document.setContent("正文 " + title);
        document.setSlug("post-" + bizId);
        document.setPublishTime(publishTime);
        document.setViewCount(10L);
        return document;
    }
}
