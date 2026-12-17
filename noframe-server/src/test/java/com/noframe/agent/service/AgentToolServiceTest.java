package com.noframe.agent.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.service.AiSearchService;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.note.mapper.BlogNoteLinkMapper;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.tag.mapper.BlogTagMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class AgentToolServiceTest {

    private AgentToolService service() {
        return new AgentToolService(
                new ObjectMapper(),
                mock(AiConfigService.class),
                mock(AiSearchService.class),
                mock(BlogArticleMapper.class),
                mock(BlogArticleTagMapper.class),
                mock(BlogNoteMapper.class),
                mock(BlogNoteTagMapper.class),
                mock(BlogNoteLinkMapper.class),
                mock(BlogTagMapper.class),
                mock(BlogCategoryMapper.class),
                mock(BlogProjectMapper.class));
    }

    @Test
    void freeWritingOnlyExposesTaxonomyAndProposalTools() {
        List<String> names = toolNames(service().toolDefinitions(AgentToolService.WRITE_ARTICLE, true));

        assertEquals(List.of("list_taxonomy", "propose_article"), names);
    }

    @Test
    void siteWritingKeepsResearchTools() {
        List<String> names = toolNames(service().toolDefinitions(AgentToolService.WRITE_ARTICLE, false));

        assertTrue(names.contains("search_site"));
        assertTrue(names.contains("get_site_stats"));
        assertTrue(names.contains("list_my_drafts"));
        assertTrue(names.contains("get_article"));
        assertTrue(names.contains("propose_article"));
        assertFalse(names.contains("propose_note_merge"));
    }

    @SuppressWarnings("unchecked")
    private List<String> toolNames(List<Map<String, Object>> tools) {
        return tools.stream().map(tool -> {
            Map<String, Object> function = (Map<String, Object>) tool.get("function");
            return (String) function.get("name");
        }).toList();
    }
}
