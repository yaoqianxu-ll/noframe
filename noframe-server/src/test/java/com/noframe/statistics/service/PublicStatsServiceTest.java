package com.noframe.statistics.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.statistics.mapper.PublicStatsMapper;
import com.noframe.statistics.vo.PublicStatsVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PublicStatsServiceTest {

    @Mock
    private BlogArticleMapper articleMapper;
    @Mock
    private BlogNoteMapper noteMapper;
    @Mock
    private BlogProjectMapper projectMapper;
    @Mock
    private BlogLabMapper labMapper;
    @Mock
    private PublicStatsMapper publicStatsMapper;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    private PublicStatsService service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, BlogArticle.class);
        TableInfoHelper.initTableInfo(assistant, BlogNote.class);
        TableInfoHelper.initTableInfo(assistant, BlogProject.class);
        TableInfoHelper.initTableInfo(assistant, BlogLab.class);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(any())).thenReturn(null);

        LocalDateTime today = LocalDate.now().atTime(10, 0);
        BlogArticle article = new BlogArticle();
        article.setId(1L);
        article.setTitle("统计文章");
        article.setSlug("stats-article");
        article.setContent("你好世界 hello world");
        article.setViewCount(10L);
        article.setPublishTime(today);

        BlogNote note = new BlogNote();
        note.setId(2L);
        note.setTitle("统计笔记");
        note.setSlug("stats-note");
        note.setContent("笔记内容");
        note.setViewCount(5L);
        note.setPublishTime(today.minusDays(1));

        when(articleMapper.selectList(any())).thenReturn(List.of(article));
        when(noteMapper.selectList(any())).thenReturn(List.of(note));
        when(projectMapper.selectList(any())).thenReturn(List.of());
        when(labMapper.selectList(any())).thenReturn(List.of());
        when(articleMapper.selectReadingTotals()).thenReturn(Map.<String, Object>of(
                "readCount", 10L,
                "totalSeconds", 600L,
                "completeCount", 4L));
        when(publicStatsMapper.selectTagStats())
                .thenReturn(List.of(Map.<String, Object>of("name", "Vue", "cnt", 2L)));
        when(publicStatsMapper.selectCategoryStats())
                .thenReturn(List.of(Map.<String, Object>of("name", "技术", "cnt", 2L)));
        when(publicStatsMapper.selectTagStatsByYear(anyInt()))
                .thenReturn(List.of(Map.<String, Object>of("name", "Vue", "cnt", 2L)));
        when(publicStatsMapper.selectCategoryStatsByYear(anyInt()))
                .thenReturn(List.of(Map.<String, Object>of("name", "技术", "cnt", 2L)));

        service = new PublicStatsService(articleMapper, noteMapper, projectMapper, labMapper,
                publicStatsMapper, redisTemplate, new ObjectMapper());
    }

    @Test
    void shouldBuildOverviewFromPublishedContent() {
        PublicStatsVO stats = service.overview();

        assertNull(stats.getYear());
        assertEquals(1, stats.getTotals().getArticles());
        assertEquals(1, stats.getTotals().getNotes());
        assertEquals(0, stats.getTotals().getProjects());
        assertEquals(10L, stats.getTotals().getWords());
        assertEquals(15L, stats.getTotals().getViews());
        assertEquals(2, stats.getDays().size());
        assertEquals(2, stats.getStreak().getCurrent());
        assertEquals(2, stats.getStreak().getLongest());
        assertEquals(60D, stats.getReading().getAverageSeconds());
        assertEquals(40D, stats.getReading().getCompletionRate());
        assertEquals(1, stats.getTopArticles().size());
        assertEquals("Vue", stats.getTags().get(0).getName());
        assertNotNull(stats.getFirstContent());
        assertNotNull(stats.getLastContent());
        assertTrue(stats.getYears().contains(LocalDate.now().getYear()));
    }

    @Test
    void shouldBuildAnnualReportWithTwelveMonths() {
        PublicStatsVO stats = service.annual(LocalDate.now().getYear());

        assertEquals(LocalDate.now().getYear(), stats.getYear());
        assertEquals(12, stats.getMonths().size());
        assertEquals(1, stats.getTotals().getArticles());
        assertEquals(1, stats.getTotals().getNotes());
        assertEquals(10L, stats.getTotals().getWords());
        assertNull(stats.getReading());
        assertNotNull(stats.getLastContent());
    }
}
