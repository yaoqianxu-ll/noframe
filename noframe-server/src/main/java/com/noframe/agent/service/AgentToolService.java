package com.noframe.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.agent.vo.AgentOptionsVO;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.service.AiSearchService;
import com.noframe.ai.vo.AiSearchResultVO;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteLinkMapper;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.search.util.SearchTextUtils;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Agent 工具集：只读工具查询站内内容，写工具只生成预览提案，绝不直接落库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentToolService {

    public static final String WRITE_ARTICLE = "WRITE_ARTICLE";
    public static final String ORGANIZE_ARTICLE = "ORGANIZE_ARTICLE";
    public static final String ORGANIZE_NOTE = "ORGANIZE_NOTE";
    public static final String MERGE_NOTES = "MERGE_NOTES";
    public static final String SOURCE_SITE = "SITE";
    public static final String SOURCE_FREE = "FREE";

    private static final int MAX_ARTICLE_CONTENT = 12_000;
    private static final int MAX_NOTE_CONTENT = 12_000;
    private static final int MAX_SEARCH_LIMIT = 10;
    private static final int MAX_MERGE_TOTAL_CHARS = 8000;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ObjectMapper objectMapper;
    private final AiConfigService configService;
    private final AiSearchService aiSearchService;
    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogNoteTagMapper noteTagMapper;
    private final BlogNoteLinkMapper noteLinkMapper;
    private final BlogTagMapper tagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final BlogProjectMapper projectMapper;

    /** 一次工具调用所属的运行上下文。 */
    public record ToolContext(Long userId, boolean admin, String action) {
    }

    /** 工具执行结果；proposal 非空表示模型已提交可预览的落库提案。 */
    public record ToolExecution(Object result, AgentProposal proposal, boolean failed, String message) {
    }

    public record TagResolution(List<Long> tagIds, List<String> newTagNames) {
    }

    // ------------------------------------------------------------------
    // 工具定义
    // ------------------------------------------------------------------

    public List<Map<String, Object>> toolDefinitions(String action, boolean freeWriting) {
        List<Map<String, Object>> tools = new ArrayList<>();
        if (!freeWriting) {
            tools.add(function("search_site",
                    "检索站内已发布的文章、笔记与作品，用于选题、资料收集与关联内容。",
                    properties(
                            prop("query", "string", "检索关键词或自然语言问题"),
                            prop("type", "string", "内容类型：ARTICLE / NOTE / PROJECT / ALL"),
                            prop("limit", "integer", "返回条数，1-10")
                    ), List.of("query")));
            tools.add(function("get_site_stats",
                    "查看站点内容统计：已发布 / 草稿数量、标签与分类数量。",
                    properties(), List.of()));
        }
        switch (action) {
            case WRITE_ARTICLE -> {
                if (!freeWriting) {
                    tools.add(function("list_my_drafts",
                            "列出当前用户最近的文章草稿，用于选择要润色的草稿。",
                            properties(prop("limit", "integer", "返回条数，1-20")), List.of()));
                    tools.add(function("get_article",
                            "读取一篇文章的完整内容与元数据。只能读取自己的文章或管理员可读的文章。",
                            properties(prop("articleId", "integer", "文章 ID")), List.of("articleId")));
                }
                tools.add(function("list_taxonomy",
                        "列出可用的分类与标签。写文章时优先使用已有标签。",
                        properties(prop("type", "string", "ARTICLE / NOTE / ALL")), List.of()));
                tools.add(function("propose_article",
                        "提交文章草稿预览。新建时 articleId 留空；润色已有草稿时填写 articleId。"
                                + "必须提供完整标题和正文，工具不会直接发布，只会生成待作者确认的预览。",
                        properties(
                                prop("articleId", "integer", "要润色的草稿 ID，新建时留空"),
                                prop("title", "string", "文章标题；润色时可留空沿用原标题"),
                                prop("subtitle", "string", "副标题，可选"),
                                prop("summary", "string", "摘要，不超过 500 字"),
                                prop("content", "string", "完整 Markdown 正文"),
                                prop("categoryId", "integer", "分类 ID，可选"),
                                prop("tagIds", "array", "已有标签 ID 列表"),
                                arrayProp("tagNames", "string", "标签名称列表，不存在的标签会在确认时新建"),
                                prop("seoTitle", "string", "SEO 标题，可选"),
                                prop("seoDescription", "string", "SEO 描述，可选"),
                                prop("seoKeywords", "string", "SEO 关键词，可选"),
                                prop("note", "string", "本次修改的简要说明")
                        ), List.of("content")));
            }
            case ORGANIZE_ARTICLE -> {
                tools.add(function("get_article",
                        "读取一篇文章的完整内容与元数据，整理前必须先读取。",
                        properties(prop("articleId", "integer", "文章 ID")), List.of("articleId")));
                tools.add(function("list_taxonomy",
                        "列出可用的分类与标签。",
                        properties(prop("type", "string", "ARTICLE / NOTE / ALL")), List.of()));
                tools.add(function("propose_article_update",
                        "提交文章整理预览：自动标签、摘要、正文结构与关联内容。"
                                + "只填写需要修改的字段，未填写的字段保持原样。",
                        properties(
                                prop("articleId", "integer", "文章 ID"),
                                prop("title", "string", "标题，可选"),
                                prop("subtitle", "string", "副标题，可选"),
                                prop("summary", "string", "摘要，可选"),
                                prop("content", "string", "完整新正文，可选；保持原文时不要传"),
                                prop("categoryId", "integer", "分类 ID，可选"),
                                prop("tagIds", "array", "完整的新标签 ID 列表"),
                                arrayProp("tagNames", "string", "完整的新标签名称列表"),
                                prop("seoTitle", "string", "SEO 标题，可选"),
                                prop("seoDescription", "string", "SEO 描述，可选"),
                                prop("seoKeywords", "string", "SEO 关键词，可选"),
                                prop("note", "string", "本次整理说明")
                        ), List.of("articleId")));
            }
            case ORGANIZE_NOTE, MERGE_NOTES -> {
                tools.add(function("list_notes",
                        "列出最近的笔记（仅管理员），可按关键词过滤。",
                        properties(
                                prop("keyword", "string", "标题关键词，可选"),
                                prop("limit", "integer", "返回条数，1-20")
                        ), List.of()));
                tools.add(function("get_note",
                        "读取一篇笔记的完整内容与双向链接信息（仅管理员）。",
                        properties(prop("noteId", "integer", "笔记 ID")), List.of("noteId")));
                tools.add(function("list_taxonomy",
                        "列出可用的分类与标签。",
                        properties(prop("type", "string", "ARTICLE / NOTE / ALL")), List.of()));
                if (ORGANIZE_NOTE.equals(action)) {
                    tools.add(function("propose_note_update",
                            "提交笔记整理预览：自动标签、摘要、双向链接与关联文章。"
                                    + "只填写需要修改的字段，未填写的字段保持原样。",
                            properties(
                                    prop("noteId", "integer", "笔记 ID"),
                                    prop("title", "string", "标题，可选"),
                                    prop("summary", "string", "摘要，可选"),
                                    prop("content", "string", "完整新正文，可选；保持原文时不要传"),
                                    prop("categoryId", "integer", "分类 ID，可选"),
                                    prop("tagIds", "array", "完整的新标签 ID 列表"),
                                    arrayProp("tagNames", "string", "完整的新标签名称列表"),
                                    prop("note", "string", "本次整理说明")
                            ), List.of("noteId")));
                } else {
                    tools.add(function("propose_note_merge",
                            "提交重复笔记合并预览：把 sourceNoteIds 合并进 targetNoteId。"
                                    + "必须提供合并后的完整标题与正文；确认后源笔记会被删除，请保留所有有效信息。",
                            properties(
                                    prop("targetNoteId", "integer", "合并后保留的目标笔记 ID"),
                                    arrayProp("sourceNoteIds", "integer", "被合并并删除的重复笔记 ID 列表，最多 5 篇"),
                                    prop("title", "string", "合并后的标题"),
                                    prop("summary", "string", "合并后的摘要"),
                                    prop("content", "string", "合并后的完整 Markdown 正文"),
                                    prop("categoryId", "integer", "分类 ID，可选"),
                                    prop("tagIds", "array", "合并后的标签 ID 列表"),
                                    arrayProp("tagNames", "string", "合并后的标签名称列表"),
                                    prop("note", "string", "合并说明")
                            ), List.of("targetNoteId", "sourceNoteIds", "title", "content")));
                }
            }
            default -> throw new BusinessException("不支持的 Agent 动作");
        }
        return tools;
    }

    // ------------------------------------------------------------------
    // 工具执行
    // ------------------------------------------------------------------

    public ToolExecution execute(String toolName, String argumentsJson, ToolContext context) {
        Map<String, Object> args = parseArguments(argumentsJson);
        return switch (toolName) {
            case "search_site" -> new ToolExecution(searchSite(
                    stringArg(args, "query"), stringArg(args, "type"), intArg(args, "limit", 6)), null, false, "");
            case "get_site_stats" -> new ToolExecution(siteStats(), null, false, "");
            case "list_my_drafts" -> new ToolExecution(listMyDrafts(context, intArg(args, "limit", 10)), null, false, "");
            case "get_article" -> new ToolExecution(getArticle(context, longArg(args, "articleId")), null, false, "");
            case "list_notes" -> new ToolExecution(listNotes(context, stringArg(args, "keyword"), intArg(args, "limit", 10)), null, false, "");
            case "get_note" -> new ToolExecution(getNote(context, longArg(args, "noteId")), null, false, "");
            case "list_taxonomy" -> new ToolExecution(taxonomy(stringArg(args, "type")), null, false, "");
            case "propose_article" -> proposeArticle(context, args);
            case "propose_article_update" -> proposeArticleUpdate(context, args);
            case "propose_note_update" -> proposeNoteUpdate(context, args);
            case "propose_note_merge" -> proposeNoteMerge(context, args);
            default -> throw new BusinessException("未知工具：" + toolName);
        };
    }

    // ------------------------------------------------------------------
    // 只读工具
    // ------------------------------------------------------------------

    private List<Map<String, Object>> searchSite(String query, String type, int limit) {
        String clean = query == null ? "" : query.trim();
        if (!StringUtils.hasText(clean)) {
            throw new BusinessException("检索关键词不能为空");
        }
        int size = Math.max(1, Math.min(MAX_SEARCH_LIMIT, limit));
        AiSettings settings = configService.settings();
        if (settings.searchReady()) {
            try {
                String searchType = StringUtils.hasText(type) && !"ALL".equalsIgnoreCase(type)
                        ? type.trim().toUpperCase(Locale.ROOT) : null;
                List<AiSearchResultVO> results = aiSearchService.search(clean, searchType, size);
                if (!results.isEmpty()) {
                    List<Map<String, Object>> mapped = new ArrayList<>();
                    for (AiSearchResultVO result : results) {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("type", result.getType());
                        item.put("id", result.getId());
                        item.put("title", result.getTitle());
                        item.put("url", result.getUrl());
                        item.put("heading", result.getHeading());
                        item.put("snippet", result.getSnippet());
                        mapped.add(item);
                    }
                    return mapped;
                }
            } catch (Exception e) {
                log.warn("Agent 语义检索失败，降级为数据库关键词检索: {}", e.getMessage());
            }
        }
        return searchDatabase(clean, type, size);
    }

    private List<Map<String, Object>> searchDatabase(String query, String type, int size) {
        List<Map<String, Object>> results = new ArrayList<>();
        boolean all = !StringUtils.hasText(type) || "ALL".equalsIgnoreCase(type);
        String wanted = all ? "" : type.trim().toUpperCase(Locale.ROOT);
        if (all || "ARTICLE".equals(wanted)) {
            List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                    .eq(BlogArticle::getStatus, 1)
                    .eq(BlogArticle::getReviewStatus, 2)
                    .and(w -> w.like(BlogArticle::getTitle, query)
                            .or().like(BlogArticle::getSummary, query)
                            .or().like(BlogArticle::getContent, query))
                    .orderByDesc(BlogArticle::getViewCount)
                    .last("LIMIT " + size));
            for (BlogArticle article : articles) {
                results.add(searchItem("ARTICLE", article.getId(), article.getTitle(), article.getSlug(),
                        article.getSummary(), article.getContent(), "/journal/" + article.getSlug(), query));
            }
        }
        if (all || "NOTE".equals(wanted)) {
            List<BlogNote> notes = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                    .eq(BlogNote::getStatus, 1)
                    .and(w -> w.like(BlogNote::getTitle, query)
                            .or().like(BlogNote::getSummary, query)
                            .or().like(BlogNote::getContent, query))
                    .orderByDesc(BlogNote::getViewCount)
                    .last("LIMIT " + size));
            for (BlogNote note : notes) {
                results.add(searchItem("NOTE", note.getId(), note.getTitle(), note.getSlug(),
                        note.getSummary(), note.getContent(), "/notes/" + note.getSlug(), query));
            }
        }
        if (all || "PROJECT".equals(wanted)) {
            List<BlogProject> projects = projectMapper.selectList(new LambdaQueryWrapper<BlogProject>()
                    .eq(BlogProject::getStatus, 1)
                    .and(w -> w.like(BlogProject::getTitle, query)
                            .or().like(BlogProject::getSummary, query)
                            .or().like(BlogProject::getContent, query))
                    .orderByDesc(BlogProject::getSort)
                    .last("LIMIT " + size));
            for (BlogProject project : projects) {
                results.add(searchItem("PROJECT", project.getId(), project.getTitle(), project.getSlug(),
                        project.getSummary(), project.getContent(), "/works/" + project.getSlug(), query));
            }
        }
        return results.stream().limit(size).toList();
    }

    private Map<String, Object> searchItem(String type, Long id, String title, String slug,
                                           String summary, String content, String url, String query) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("id", id);
        item.put("title", title);
        item.put("slug", slug);
        item.put("url", url);
        item.put("snippet", SearchTextUtils.snippet(
                StringUtils.hasText(summary) ? summary : content, query, 240));
        return item;
    }

    private Map<String, Object> siteStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        Map<String, Object> articles = new LinkedHashMap<>();
        articles.put("published", articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1).eq(BlogArticle::getReviewStatus, 2)));
        articles.put("drafts", articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 0)));
        articles.put("totalViews", sumColumn(articleMapper.selectObjs(
                new QueryWrapper<BlogArticle>().select("COALESCE(SUM(view_count), 0)"))));
        Map<String, Object> notes = new LinkedHashMap<>();
        notes.put("published", noteMapper.selectCount(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)));
        notes.put("drafts", noteMapper.selectCount(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 0)));
        notes.put("totalViews", sumColumn(noteMapper.selectObjs(
                new QueryWrapper<BlogNote>().select("COALESCE(SUM(view_count), 0)"))));
        Map<String, Object> projects = new LinkedHashMap<>();
        projects.put("published", projectMapper.selectCount(new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1)));
        stats.put("articles", articles);
        stats.put("notes", notes);
        stats.put("projects", projects);
        stats.put("tags", tagMapper.selectCount(null));
        stats.put("categories", categoryMapper.selectCount(null));
        return stats;
    }

    private long sumColumn(List<Object> values) {
        if (values == null || values.isEmpty() || values.get(0) == null) {
            return 0L;
        }
        Object value = values.get(0);
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private List<Map<String, Object>> listMyDrafts(ToolContext context, int limit) {
        int size = Math.max(1, Math.min(20, limit));
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getAuthorId, context.userId())
                .eq(BlogArticle::getStatus, 0)
                .orderByDesc(BlogArticle::getUpdateTime)
                .last("LIMIT " + size));
        List<Map<String, Object>> result = new ArrayList<>();
        for (BlogArticle article : articles) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", article.getId());
            item.put("title", article.getTitle());
            item.put("summary", article.getSummary());
            item.put("reviewStatus", article.getReviewStatus());
            item.put("updateTime", format(article.getUpdateTime()));
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> getArticle(ToolContext context, Long articleId) {
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        requireReadableArticle(article, context);
        Map<String, Object> result = articleSnapshot(article, MAX_ARTICLE_CONTENT);
        if (article.getCategoryId() != null) {
            BlogCategory category = categoryMapper.selectById(article.getCategoryId());
            result.put("categoryName", category == null ? null : category.getName());
        }
        return result;
    }

    private List<Map<String, Object>> listNotes(ToolContext context, String keyword, int limit) {
        requireAdmin(context);
        int size = Math.max(1, Math.min(20, limit));
        LambdaQueryWrapper<BlogNote> wrapper = new LambdaQueryWrapper<BlogNote>()
                .orderByDesc(BlogNote::getUpdateTime)
                .last("LIMIT " + size);
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogNote::getTitle, value).or().like(BlogNote::getSummary, value));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (BlogNote note : noteMapper.selectList(wrapper)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", note.getId());
            item.put("title", note.getTitle());
            item.put("summary", note.getSummary());
            item.put("status", note.getStatus());
            item.put("viewCount", note.getViewCount());
            item.put("updateTime", format(note.getUpdateTime()));
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> getNote(ToolContext context, Long noteId) {
        requireAdmin(context);
        BlogNote note = requireNote(noteId);
        Map<String, Object> result = noteSnapshot(note, MAX_NOTE_CONTENT);
        if (note.getCategoryId() != null) {
            BlogCategory category = categoryMapper.selectById(note.getCategoryId());
            result.put("categoryName", category == null ? null : category.getName());
        }
        result.put("outgoingLinkCount", noteLinkMapper.selectCount(
                new LambdaQueryWrapper<com.noframe.note.entity.BlogNoteLink>()
                        .eq(com.noframe.note.entity.BlogNoteLink::getSourceNoteId, noteId)));
        result.put("backlinkCount", noteLinkMapper.selectCount(
                new LambdaQueryWrapper<com.noframe.note.entity.BlogNoteLink>()
                        .eq(com.noframe.note.entity.BlogNoteLink::getTargetNoteId, noteId)));
        return result;
    }

    private Map<String, Object> taxonomy(String type) {
        boolean note = "NOTE".equalsIgnoreCase(type);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tags", tagMapper.selectList(new LambdaQueryWrapper<BlogTag>()
                        .orderByAsc(BlogTag::getId).last("LIMIT 100"))
                .stream().map(tag -> Map.of("id", tag.getId(), "name", tag.getName())).toList());
        LambdaQueryWrapper<BlogCategory> wrapper = new LambdaQueryWrapper<BlogCategory>()
                .orderByAsc(BlogCategory::getSort).orderByAsc(BlogCategory::getId);
        if (StringUtils.hasText(type) && !"ALL".equalsIgnoreCase(type)) {
            wrapper.eq(BlogCategory::getType, note ? "NOTE" : "ARTICLE");
        }
        result.put("categories", categoryMapper.selectList(wrapper).stream()
                .map(category -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", category.getId());
                    item.put("name", category.getName());
                    item.put("type", category.getType());
                    return item;
                }).toList());
        return result;
    }

    // ------------------------------------------------------------------
    // 写工具：只生成提案
    // ------------------------------------------------------------------

    private ToolExecution proposeArticle(ToolContext context, Map<String, Object> args) {
        Long articleId = longArg(args, "articleId");
        BlogArticle existing = null;
        if (articleId != null) {
            BlogArticle article = articleMapper.selectById(articleId);
            if (article == null) {
                throw new BusinessException("文章不存在");
            }
            if (!Objects.equals(article.getAuthorId(), context.userId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能润色自己的文章");
            }
            if (article.getStatus() == null || article.getStatus() != 0
                    || Objects.equals(article.getReviewStatus(), 1)) {
                throw new BusinessException("只能润色草稿；审核中或已发布的文章请使用整理 Agent，由作者确认后走对应流程");
            }
            existing = article;
        }
        String title = optionalString(args, "title", 200);
        if (title == null && existing != null) {
            title = existing.getTitle();
        }
        if (title == null) {
            throw new BusinessException("标题不能为空");
        }
        String content = requiredString(args, "content", 60_000, "正文");
        if (existing != null && existing.getContent() != null
                && existing.getContent().length() > MAX_ARTICLE_CONTENT) {
            throw new BusinessException("原文超过 Agent 可完整读取的长度，禁止整体重写，请缩短草稿后重试");
        }
        TagResolution tags = resolveTags(args);
        Long categoryId = longArg(args, "categoryId");
        validateCategory(categoryId, "ARTICLE");
        AgentProposal proposal = AgentProposal.builder()
                .applyType(articleId == null ? "CREATE_ARTICLE" : "UPDATE_ARTICLE")
                .articleId(articleId)
                .title(title)
                .subtitle(optionalString(args, "subtitle", 255))
                .summary(optionalString(args, "summary", 500))
                .content(content)
                .categoryId(categoryId)
                .tagIds(tags.tagIds())
                .newTagNames(tags.newTagNames())
                .seoTitle(optionalString(args, "seoTitle", 200))
                .seoDescription(optionalString(args, "seoDescription", 500))
                .seoKeywords(optionalString(args, "seoKeywords", 255))
                .note(optionalString(args, "note", 500))
                .build();
        return new ToolExecution(Map.of("ok", true, "message", "已生成文章预览，等待作者确认"), proposal, false, "");
    }

    private ToolExecution proposeArticleUpdate(ToolContext context, Map<String, Object> args) {
        Long articleId = longArg(args, "articleId");
        if (articleId == null) {
            throw new BusinessException("请提供 articleId");
        }
        BlogArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        requireOrganizableArticle(article, context);
        String title = optionalString(args, "title", 200);
        String summary = optionalString(args, "summary", 500);
        String content = optionalString(args, "content", 60_000);
        if (content != null && article.getContent() != null
                && article.getContent().length() > MAX_ARTICLE_CONTENT) {
            throw new BusinessException("原文超过 Agent 可完整读取的长度，禁止整体重写；请只整理摘要或标签");
        }
        Long categoryId = has(args, "categoryId") ? longArg(args, "categoryId") : null;
        boolean hasTags = has(args, "tagIds") || has(args, "tagNames");
        if (title == null && summary == null && content == null && categoryId == null && !hasTags
                && !has(args, "subtitle") && !has(args, "seoTitle")
                && !has(args, "seoDescription") && !has(args, "seoKeywords")) {
            throw new BusinessException("没有需要修改的字段，请至少提供一个字段");
        }
        if (categoryId != null) {
            validateCategory(categoryId, "ARTICLE");
        }
        TagResolution tags = hasTags ? resolveTags(args) : null;
        AgentProposal proposal = AgentProposal.builder()
                .applyType("UPDATE_ARTICLE")
                .articleId(articleId)
                .title(title)
                .subtitle(optionalString(args, "subtitle", 255))
                .summary(summary)
                .content(content)
                .categoryId(categoryId)
                .tagIds(tags == null ? null : tags.tagIds())
                .newTagNames(tags == null ? null : tags.newTagNames())
                .seoTitle(optionalString(args, "seoTitle", 200))
                .seoDescription(optionalString(args, "seoDescription", 500))
                .seoKeywords(optionalString(args, "seoKeywords", 255))
                .note(optionalString(args, "note", 500))
                .build();
        return new ToolExecution(Map.of("ok", true, "message", "已生成文章整理预览，等待作者确认"), proposal, false, "");
    }

    private ToolExecution proposeNoteUpdate(ToolContext context, Map<String, Object> args) {
        requireAdmin(context);
        Long noteId = longArg(args, "noteId");
        if (noteId == null) {
            throw new BusinessException("请提供 noteId");
        }
        BlogNote note = requireNote(noteId);
        String title = optionalString(args, "title", 200);
        String summary = optionalString(args, "summary", 500);
        String content = optionalString(args, "content", 60_000);
        if (content != null && note.getContent() != null && note.getContent().length() > MAX_NOTE_CONTENT) {
            throw new BusinessException("原文超过 Agent 可完整读取的长度，禁止整体重写；请只整理摘要或标签");
        }
        Long categoryId = has(args, "categoryId") ? longArg(args, "categoryId") : null;
        boolean hasTags = has(args, "tagIds") || has(args, "tagNames");
        if (title == null && summary == null && content == null && categoryId == null && !hasTags) {
            throw new BusinessException("没有需要修改的字段，请至少提供一个字段");
        }
        if (categoryId != null) {
            validateCategory(categoryId, "NOTE");
        }
        TagResolution tags = hasTags ? resolveTags(args) : null;
        AgentProposal proposal = AgentProposal.builder()
                .applyType("UPDATE_NOTE")
                .noteId(noteId)
                .title(title)
                .summary(summary)
                .content(content)
                .categoryId(categoryId)
                .tagIds(tags == null ? null : tags.tagIds())
                .newTagNames(tags == null ? null : tags.newTagNames())
                .note(optionalString(args, "note", 500))
                .build();
        return new ToolExecution(Map.of("ok", true, "message", "已生成笔记整理预览，等待作者确认"), proposal, false, "");
    }

    private ToolExecution proposeNoteMerge(ToolContext context, Map<String, Object> args) {
        requireAdmin(context);
        Long targetNoteId = longArg(args, "targetNoteId");
        List<Long> sourceIds = longList(args, "sourceNoteIds");
        if (targetNoteId == null) {
            throw new BusinessException("请提供 targetNoteId");
        }
        if (sourceIds.isEmpty()) {
            throw new BusinessException("请提供需要合并的 sourceNoteIds");
        }
        if (sourceIds.size() > 5) {
            throw new BusinessException("一次最多合并 5 篇重复笔记");
        }
        Set<Long> uniqueSources = new LinkedHashSet<>(sourceIds);
        uniqueSources.remove(targetNoteId);
        if (uniqueSources.isEmpty()) {
            throw new BusinessException("源笔记不能与目标笔记相同");
        }
        BlogNote mergeTarget = requireNote(targetNoteId);
        if (mergeTarget.getContent() != null && mergeTarget.getContent().length() > MAX_NOTE_CONTENT) {
            throw new BusinessException("目标笔记超过 Agent 可完整读取的长度，请缩短后再合并");
        }
        for (Long sourceId : uniqueSources) {
            BlogNote source = requireNote(sourceId);
            if (source.getContent() != null && source.getContent().length() > MAX_NOTE_CONTENT) {
                throw new BusinessException("待合并笔记超过 Agent 可完整读取的长度，请缩短后再合并");
            }
        }
        int totalChars = mergeTarget.getContent() == null ? 0 : mergeTarget.getContent().length();
        for (Long sourceId : uniqueSources) {
            BlogNote source = requireNote(sourceId);
            totalChars += source.getContent() == null ? 0 : source.getContent().length();
        }
        if (totalChars > MAX_MERGE_TOTAL_CHARS) {
            throw new BusinessException("待合并内容合计超过 8000 字，一次输出可能被截断；请减少合并篇数或先精简内容");
        }
        String title = requiredString(args, "title", 200, "合并后的标题");
        String content = requiredString(args, "content", 60_000, "合并后的正文");
        TagResolution tags = has(args, "tagIds") || has(args, "tagNames") ? resolveTags(args) : null;
        Long categoryId = has(args, "categoryId") ? longArg(args, "categoryId") : null;
        if (categoryId != null) {
            validateCategory(categoryId, "NOTE");
        }
        AgentProposal proposal = AgentProposal.builder()
                .applyType("MERGE_NOTES")
                .targetNoteId(targetNoteId)
                .sourceNoteIds(new ArrayList<>(uniqueSources))
                .title(title)
                .summary(optionalString(args, "summary", 500))
                .content(content)
                .categoryId(categoryId)
                .tagIds(tags == null ? null : tags.tagIds())
                .newTagNames(tags == null ? null : tags.newTagNames())
                .note(optionalString(args, "note", 500))
                .build();
        return new ToolExecution(Map.of("ok", true, "message", "已生成合并预览，确认后将删除源笔记"), proposal, false, "");
    }

    // ------------------------------------------------------------------
    // 选项与快照
    // ------------------------------------------------------------------

    public AgentOptionsVO options(Long userId, boolean admin) {
        AiSettings settings = configService.settings();
        AgentOptionsVO vo = new AgentOptionsVO();
        vo.setAiReady(settings.agentReady());
        vo.setModel(settings.chatModel());
        vo.setNoteEnabled(admin);
        List<AgentOptionsVO.ArticleOption> articles = new ArrayList<>();
        for (BlogArticle article : articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getAuthorId, userId)
                .orderByDesc(BlogArticle::getUpdateTime)
                .last("LIMIT 50"))) {
            AgentOptionsVO.ArticleOption option = new AgentOptionsVO.ArticleOption();
            option.setId(article.getId());
            option.setTitle(article.getTitle());
            option.setStatus(article.getStatus());
            option.setReviewStatus(article.getReviewStatus());
            option.setUpdateTime(format(article.getUpdateTime()));
            articles.add(option);
        }
        vo.setArticles(articles);
        if (admin) {
            List<AgentOptionsVO.NoteOption> notes = new ArrayList<>();
            for (BlogNote note : noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                    .orderByDesc(BlogNote::getUpdateTime)
                    .last("LIMIT 100"))) {
                AgentOptionsVO.NoteOption option = new AgentOptionsVO.NoteOption();
                option.setId(note.getId());
                option.setTitle(note.getTitle());
                option.setStatus(note.getStatus());
                option.setUpdateTime(format(note.getUpdateTime()));
                notes.add(option);
            }
            vo.setNotes(notes);
        } else {
            vo.setNotes(List.of());
        }
        vo.setTags(tagMapper.selectList(new LambdaQueryWrapper<BlogTag>()
                        .orderByAsc(BlogTag::getId).last("LIMIT 100"))
                .stream().map(AgentOptionsVO.TagOption::of).toList());
        vo.setCategories(categoryMapper.selectList(new LambdaQueryWrapper<BlogCategory>()
                        .orderByAsc(BlogCategory::getSort).orderByAsc(BlogCategory::getId))
                .stream().map(AgentOptionsVO.CategoryOption::of).toList());
        return vo;
    }

    public Map<String, Object> articleSnapshot(BlogArticle article, int maxContent) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "ARTICLE");
        result.put("id", article.getId());
        result.put("title", article.getTitle());
        result.put("subtitle", article.getSubtitle());
        result.put("slug", article.getSlug());
        result.put("summary", article.getSummary());
        result.put("categoryId", article.getCategoryId());
        result.put("status", article.getStatus());
        result.put("reviewStatus", article.getReviewStatus());
        result.put("updateTime", format(article.getUpdateTime()));
        List<BlogTag> tags = articleTagMapper.selectTagsByArticleId(article.getId());
        result.put("tagIds", tags.stream().map(BlogTag::getId).toList());
        result.put("tagNames", tags.stream().map(BlogTag::getName).toList());
        String content = article.getContent() == null ? "" : article.getContent();
        boolean truncated = content.length() > maxContent;
        result.put("content", truncated ? content.substring(0, maxContent) : content);
        result.put("contentTruncated", truncated);
        return result;
    }

    public Map<String, Object> noteSnapshot(BlogNote note, int maxContent) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "NOTE");
        result.put("id", note.getId());
        result.put("title", note.getTitle());
        result.put("slug", note.getSlug());
        result.put("summary", note.getSummary());
        result.put("categoryId", note.getCategoryId());
        result.put("status", note.getStatus());
        result.put("updateTime", format(note.getUpdateTime()));
        List<BlogTag> tags = noteTagMapper.selectTagsByNoteId(note.getId());
        result.put("tagIds", tags.stream().map(BlogTag::getId).toList());
        result.put("tagNames", tags.stream().map(BlogTag::getName).toList());
        String content = note.getContent() == null ? "" : note.getContent();
        boolean truncated = content.length() > maxContent;
        result.put("content", truncated ? content.substring(0, maxContent) : content);
        result.put("contentTruncated", truncated);
        return result;
    }

    public Map<String, Object> articleAuditSnapshot(BlogArticle article) {
        return articleSnapshot(article, Integer.MAX_VALUE);
    }

    public Map<String, Object> noteAuditSnapshot(BlogNote note) {
        return noteSnapshot(note, Integer.MAX_VALUE);
    }

    public Map<String, Object> articlePreviewSource(BlogArticle article) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("id", article.getId());
        source.put("title", article.getTitle());
        source.put("subtitle", article.getSubtitle());
        source.put("summary", article.getSummary());
        source.put("content", article.getContent());
        source.put("categoryId", article.getCategoryId());
        source.put("tagIds", articleTagMapper.selectTagsByArticleId(article.getId())
                .stream().map(BlogTag::getId).toList());
        source.put("seoTitle", article.getSeoTitle());
        source.put("seoDescription", article.getSeoDescription());
        source.put("seoKeywords", article.getSeoKeywords());
        return source;
    }

    public Map<String, Object> notePreviewSource(BlogNote note) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("id", note.getId());
        source.put("title", note.getTitle());
        source.put("summary", note.getSummary());
        source.put("content", note.getContent());
        source.put("categoryId", note.getCategoryId());
        source.put("tagIds", noteTagMapper.selectTagsByNoteId(note.getId())
                .stream().map(BlogTag::getId).toList());
        return source;
    }

    public String tagNames(List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return "";
        }
        List<BlogTag> tags = tagMapper.selectBatchIds(tagIds);
        return tags.stream().map(BlogTag::getName).distinct()
                .reduce((left, right) -> left + "、" + right).orElse("");
    }

    public String categoryName(Long categoryId) {
        if (categoryId == null) {
            return "";
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        return category == null ? "" : category.getName();
    }

    // ------------------------------------------------------------------
    // 辅助
    // ------------------------------------------------------------------

    private void requireReadableArticle(BlogArticle article, ToolContext context) {
        if (context.admin() || Objects.equals(article.getAuthorId(), context.userId())) {
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "无权读取这篇文章");
    }

    private void requireOrganizableArticle(BlogArticle article, ToolContext context) {
        if (Objects.equals(article.getReviewStatus(), 1)) {
            throw new BusinessException("审核中的文章暂不允许 Agent 修改");
        }
        if (context.admin()) {
            return;
        }
        if (!Objects.equals(article.getAuthorId(), context.userId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有作者或管理员可以整理这篇文章");
        }
        if (article.getStatus() == null || article.getStatus() != 0) {
            throw new BusinessException("普通作者只能整理自己的草稿；已发布文章请联系管理员或先转为草稿");
        }
    }

    private void requireAdmin(ToolContext context) {
        if (!context.admin()) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只有管理员可以操作笔记");
        }
    }

    private BlogNote requireNote(Long noteId) {
        BlogNote note = noteMapper.selectById(noteId);
        if (note == null) {
            throw new BusinessException("笔记不存在");
        }
        return note;
    }

    private void validateCategory(Long categoryId, String expectedType) {
        if (categoryId == null) {
            return;
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        if (!expectedType.equals(category.getType())) {
            throw new BusinessException("请选择正确的" + ("NOTE".equals(expectedType) ? "笔记" : "文章") + "分类");
        }
    }

    private TagResolution resolveTags(Map<String, Object> args) {
        Set<Long> ids = new LinkedHashSet<>();
        List<BlogTag> allTags = tagMapper.selectList(null);
        Map<String, Long> byName = new LinkedHashMap<>();
        for (BlogTag tag : allTags) {
            byName.put(tag.getName().trim().toLowerCase(Locale.ROOT), tag.getId());
        }
        Set<Long> validIds = allTags.stream().map(BlogTag::getId).collect(java.util.stream.Collectors.toSet());
        for (Long id : longList(args, "tagIds")) {
            if (id != null && validIds.contains(id)) {
                ids.add(id);
            }
        }
        Set<String> newNames = new LinkedHashSet<>();
        for (String name : stringList(args, "tagNames")) {
            String clean = name == null ? "" : name.trim();
            if (clean.isEmpty() || clean.length() > 30) {
                continue;
            }
            Long existing = byName.get(clean.toLowerCase(Locale.ROOT));
            if (existing != null) {
                ids.add(existing);
            } else {
                newNames.add(clean);
            }
        }
        return new TagResolution(new ArrayList<>(ids), new ArrayList<>(newNames));
    }

    private Map<String, Object> parseArguments(String json) {
        if (!StringUtils.hasText(json)) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            throw new BusinessException("工具参数不是合法 JSON");
        }
    }

    private boolean has(Map<String, Object> args, String key) {
        return args.containsKey(key) && args.get(key) != null;
    }

    private String stringArg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private String optionalString(Map<String, Object> args, String key, int max) {
        String value = stringArg(args, key);
        if (value == null || value.isBlank()) {
            return null;
        }
        value = value.trim();
        if (value.length() > max) {
            throw new BusinessException(key + " 超过长度限制");
        }
        return value;
    }

    private String requiredString(Map<String, Object> args, String key, int max, String label) {
        String value = optionalString(args, key, max);
        if (value == null) {
            throw new BusinessException(label + "不能为空");
        }
        return value;
    }

    private Long longArg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(key + " 必须是数字");
        }
    }

    private int intArg(Map<String, Object> args, String key, int fallback) {
        Object value = args.get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private List<Long> longList(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return List.of();
        }
        List<String> raw = value instanceof List<?> list
                ? list.stream().map(String::valueOf).toList()
                : Arrays.stream(String.valueOf(value).split(",")).map(String::trim).toList();
        List<Long> result = new ArrayList<>();
        for (String item : raw) {
            try {
                result.add(Long.parseLong(item.trim()));
            } catch (NumberFormatException ignored) {
                // 忽略模型生成的非法 ID
            }
        }
        return result;
    }

    private List<String> stringList(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return Arrays.stream(String.valueOf(value).split(",")).map(String::trim).toList();
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.format(DATE_FORMAT);
    }

    private Map<String, Object> function(String name, String description,
                                         Map<String, Object> properties, List<String> required) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        parameters.put("required", required);
        Map<String, Object> function = new LinkedHashMap<>();
        function.put("name", name);
        function.put("description", description);
        function.put("parameters", parameters);
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("type", "function");
        tool.put("function", function);
        return tool;
    }

    private Map<String, Object> properties(Map<String, Object>... entries) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (Map<String, Object> entry : entries) {
            entry.forEach(properties::put);
        }
        return properties;
    }

    private Map<String, Object> prop(String name, String type, String description) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", type);
        schema.put("description", description);
        if ("array".equals(type)) {
            Map<String, Object> items = new LinkedHashMap<>();
            items.put("type", "integer");
            schema.put("items", items);
        }
        return Map.of(name, schema);
    }

    private Map<String, Object> arrayProp(String name, String itemType, String description) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "array");
        schema.put("description", description);
        schema.put("items", Map.of("type", itemType));
        return Map.of(name, schema);
    }
}
