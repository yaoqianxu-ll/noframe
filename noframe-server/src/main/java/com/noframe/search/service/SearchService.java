package com.noframe.search.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.result.PageResult;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.search.entity.SearchDocument;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.mapper.SearchDocumentMapper;
import com.noframe.search.util.SearchTextUtils;
import com.noframe.search.vo.SearchResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.easyes.core.biz.EsPageInfo;
import org.dromara.easyes.core.conditions.select.LambdaEsQueryWrapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * 全站全文检索：优先 Elasticsearch，异常或未启用时回退 MySQL 模糊匹配。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final long ES_COOLDOWN_MILLIS = 30_000L;
    private static final int FALLBACK_MAX_PER_TYPE = 200;

    private final ObjectProvider<SearchDocumentMapper> mapperProvider;
    private final SearchDocumentAssembler assembler;
    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogProjectMapper projectMapper;

    /** ES 调用失败后的冷却时间，避免每次搜索都等待连接超时。 */
    private volatile long esRetryAfter = 0L;

    public PageResult<SearchResultVO> search(String keyword, String type, long page, long pageSize) {
        String value = keyword == null ? "" : keyword.trim();
        if (!StringUtils.hasText(value)) {
            return PageResult.of(List.of(), 0, page, pageSize);
        }
        SearchContentType contentType = SearchContentType.parse(type);

        PageResult<SearchResultVO> result = searchWithEs(value, contentType, page, pageSize);
        if (result != null) {
            return result;
        }
        return searchWithDatabase(value, contentType, page, pageSize);
    }

    // ------------------------------------------------------------------
    // Elasticsearch
    // ------------------------------------------------------------------

    private PageResult<SearchResultVO> searchWithEs(String keyword, SearchContentType type,
                                                    long page, long pageSize) {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null || System.currentTimeMillis() < esRetryAfter) {
            return null;
        }
        try {
            LambdaEsQueryWrapper<SearchDocument> wrapper =
                    new LambdaEsQueryWrapper<>(SearchDocument.class);
            wrapper.and(w -> w
                    .match(SearchDocument::getTitle, keyword, 4.0f)
                    .or().match(SearchDocument::getSummary, keyword, 2.0f)
                    .or().match(SearchDocument::getContent, keyword)
                    // 英文前缀命中：types -> TypeScript
                    .or().matchPhrasePrefixQuery(SearchDocument::getTitle, keyword, 4.0f)
                    .or().matchPhrasePrefixQuery(SearchDocument::getSummary, keyword, 2.0f)
                    .or().matchPhrasePrefixQuery(SearchDocument::getContent, keyword));
            if (type != null) {
                wrapper.eq(SearchDocument::getType, type.name());
            }
            EsPageInfo<SearchDocument> pageInfo = mapper.pageQuery(
                    wrapper, (int) page, (int) pageSize);
            List<SearchResultVO> records = pageInfo.getList().stream()
                    .map(this::toResult)
                    .toList();
            log.info("Search served by Elasticsearch, keyword={}, type={}, total={}",
                    keyword, type == null ? "ALL" : type, pageInfo.getTotal());
            return PageResult.of(records, pageInfo.getTotal(), page, pageSize);
        } catch (Exception e) {
            esRetryAfter = System.currentTimeMillis() + ES_COOLDOWN_MILLIS;
            log.warn("Elasticsearch 检索失败，{} 秒内回退数据库检索：{}", ES_COOLDOWN_MILLIS / 1000,
                    e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            return null;
        }
    }

    private SearchResultVO toResult(SearchDocument document) {
        SearchResultVO result = new SearchResultVO();
        result.setType(document.getType());
        result.setId(document.getBizId());
        result.setTitle(document.getTitle());
        result.setSummary(document.getSummary());
        result.setSlug(document.getSlug());
        result.setCover(document.getCover());
        result.setCategoryName(document.getCategoryName());
        result.setTags(document.getTags());
        result.setAuthorName(document.getAuthorName());
        result.setPublishTime(document.getPublishTime());
        result.setViewCount(document.getViewCount());
        result.setHighlightTitle(document.getHighlightTitle());
        result.setHighlightSummary(document.getHighlightSummary());
        result.setHighlightContent(document.getHighlightContent());
        return result;
    }

    // ------------------------------------------------------------------
    // MySQL 兜底
    // ------------------------------------------------------------------

    private PageResult<SearchResultVO> searchWithDatabase(String keyword, SearchContentType type,
                                                          long page, long pageSize) {
        log.info("Search served by MySQL fallback, keyword={}, type={}",
                keyword, type == null ? "ALL" : type);
        if (type != null) {
            return switch (type) {
                case ARTICLE -> searchArticles(keyword, page, pageSize);
                case NOTE -> searchNotes(keyword, page, pageSize);
                case PROJECT -> searchProjects(keyword, page, pageSize);
            };
        }

        long articleTotal = articleMapper.selectCount(articleWrapper(keyword));
        long noteTotal = noteMapper.selectCount(noteWrapper(keyword));
        long projectTotal = projectMapper.selectCount(projectWrapper(keyword));

        List<SearchResultVO> merged = new ArrayList<>();
        merged.addAll(fetchArticles(keyword, FALLBACK_MAX_PER_TYPE));
        merged.addAll(fetchNotes(keyword, FALLBACK_MAX_PER_TYPE));
        merged.addAll(fetchProjects(keyword, FALLBACK_MAX_PER_TYPE));
        merged.sort(Comparator.comparing(SearchResultVO::getPublishTime,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SearchResultVO::getId, Comparator.reverseOrder()));

        int from = (int) Math.min((page - 1) * pageSize, merged.size());
        int to = (int) Math.min(from + pageSize, merged.size());
        return PageResult.of(new ArrayList<>(merged.subList(from, to)),
                articleTotal + noteTotal + projectTotal, page, pageSize);
    }

    private PageResult<SearchResultVO> searchArticles(String keyword, long page, long pageSize) {
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), articleWrapper(keyword));
        List<SearchResultVO> records = result.getRecords().stream()
                .map(article -> toFallbackResult(assembler.fromArticle(article), keyword))
                .toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    private PageResult<SearchResultVO> searchNotes(String keyword, long page, long pageSize) {
        Page<BlogNote> result = noteMapper.selectPage(new Page<>(page, pageSize), noteWrapper(keyword));
        List<SearchResultVO> records = result.getRecords().stream()
                .map(note -> toFallbackResult(assembler.fromNote(note), keyword))
                .toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    private PageResult<SearchResultVO> searchProjects(String keyword, long page, long pageSize) {
        Page<BlogProject> result = projectMapper.selectPage(new Page<>(page, pageSize), projectWrapper(keyword));
        List<SearchResultVO> records = result.getRecords().stream()
                .map(project -> toFallbackResult(assembler.fromProject(project), keyword))
                .toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    private List<SearchResultVO> fetchArticles(String keyword, int limit) {
        return articleMapper.selectPage(new Page<>(1, limit), articleWrapper(keyword))
                .getRecords().stream()
                .map(article -> toFallbackResult(assembler.fromArticle(article), keyword))
                .toList();
    }

    private List<SearchResultVO> fetchNotes(String keyword, int limit) {
        return noteMapper.selectPage(new Page<>(1, limit), noteWrapper(keyword))
                .getRecords().stream()
                .map(note -> toFallbackResult(assembler.fromNote(note), keyword))
                .toList();
    }

    private List<SearchResultVO> fetchProjects(String keyword, int limit) {
        return projectMapper.selectPage(new Page<>(1, limit), projectWrapper(keyword))
                .getRecords().stream()
                .map(project -> toFallbackResult(assembler.fromProject(project), keyword))
                .toList();
    }

    private SearchResultVO toFallbackResult(SearchDocument document, String keyword) {
        SearchResultVO result = toResult(document);
        String summary = document.getSummary() == null ? "" : document.getSummary();
        String content = document.getContent() == null ? "" : document.getContent();
        String snippetSource = containsIgnoreCase(summary, keyword) || !StringUtils.hasText(content)
                ? summary : content;
        result.setHighlightTitle(SearchTextUtils.highlight(document.getTitle(), keyword));
        result.setHighlightSummary(SearchTextUtils.highlight(
                SearchTextUtils.snippet(snippetSource, keyword, 160), keyword));
        result.setHighlightContent(null);
        return result;
    }

    private LambdaQueryWrapper<BlogArticle> articleWrapper(String keyword) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .and(w -> w.like(BlogArticle::getTitle, keyword)
                        .or().like(BlogArticle::getSummary, keyword)
                        .or().like(BlogArticle::getContent, keyword))
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId);
        return wrapper;
    }

    private LambdaQueryWrapper<BlogNote> noteWrapper(String keyword) {
        return new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)
                .and(w -> w.like(BlogNote::getTitle, keyword)
                        .or().like(BlogNote::getSummary, keyword)
                        .or().like(BlogNote::getContent, keyword))
                .orderByDesc(BlogNote::getPublishTime)
                .orderByDesc(BlogNote::getId);
    }

    private LambdaQueryWrapper<BlogProject> projectWrapper(String keyword) {
        return new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1)
                .and(w -> w.like(BlogProject::getTitle, keyword)
                        .or().like(BlogProject::getSummary, keyword)
                        .or().like(BlogProject::getContent, keyword)
                        .or().like(BlogProject::getTechStack, keyword))
                .orderByDesc(BlogProject::getCreateTime)
                .orderByDesc(BlogProject::getId);
    }

    private boolean containsIgnoreCase(String text, String keyword) {
        if (!StringUtils.hasText(text) || !StringUtils.hasText(keyword)) {
            return false;
        }
        return text.toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT));
    }
}
