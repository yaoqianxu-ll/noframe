package com.noframe.search.service;

import com.noframe.ai.service.AiIndexService;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.search.entity.SearchDocument;
import com.noframe.search.mapper.SearchDocumentMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchIndexServiceTest {

    @Mock
    private ObjectProvider<SearchDocumentMapper> mapperProvider;
    @Mock
    private ObjectProvider<AiIndexService> aiIndexServiceProvider;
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

    private SearchIndexService service;

    @BeforeEach
    void setUp() {
        service = new SearchIndexService(mapperProvider, aiIndexServiceProvider, assembler, articleMapper, noteMapper, projectMapper);
    }

    @Test
    void shouldBeDisabledWithoutMapper() {
        when(mapperProvider.getIfAvailable()).thenReturn(null);

        assertFalse(service.enabled());
        assertEquals(-1, service.rebuildAll());
    }

    @Test
    void shouldIndexPublishedArticle() {
        BlogArticle article = new BlogArticle();
        article.setId(3L);
        article.setStatus(1);
        article.setReviewStatus(2);
        SearchDocument document = new SearchDocument();
        document.setId("article_3");
        when(mapperProvider.getIfAvailable()).thenReturn(searchDocumentMapper);
        when(articleMapper.selectById(3L)).thenReturn(article);
        when(assembler.fromArticle(article)).thenReturn(document);

        assertTrue(service.enabled());
        service.syncArticle(3L);

        verify(searchDocumentMapper).insert(document);
    }

    @Test
    void shouldRemoveIndexWhenArticleIsNotPublic() {
        BlogArticle article = new BlogArticle();
        article.setId(9L);
        article.setStatus(0);
        article.setReviewStatus(1);
        when(mapperProvider.getIfAvailable()).thenReturn(searchDocumentMapper);
        when(articleMapper.selectById(9L)).thenReturn(article);

        service.syncArticle(9L);

        verify(searchDocumentMapper).deleteById("article_9");
    }
}
