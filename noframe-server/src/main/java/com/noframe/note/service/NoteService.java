package com.noframe.note.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.note.dto.NoteRequest;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.entity.BlogNoteLink;
import com.noframe.note.entity.BlogNoteTag;
import com.noframe.note.mapper.BlogNoteLinkMapper;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.note.util.WikiLinkParser;
import com.noframe.note.vo.NoteBacklinkVO;
import com.noframe.note.vo.NoteGraphVO;
import com.noframe.note.vo.NoteLinkVO;
import com.noframe.note.vo.NoteLinksVO;
import com.noframe.note.vo.NoteVO;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.service.SearchIndexService;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 知识笔记服务。
 */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final BlogNoteMapper noteMapper;
    private final BlogNoteLinkMapper noteLinkMapper;
    private final BlogNoteTagMapper noteTagMapper;
    private final BlogTagMapper tagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final SearchIndexService searchIndexService;

    public PageResult<NoteVO> pagePublic(long page, long pageSize, Long categoryId, String keyword) {
        LambdaQueryWrapper<BlogNote> wrapper = new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)
                .orderByDesc(BlogNote::getPublishTime)
                .orderByDesc(BlogNote::getId);
        if (categoryId != null) {
            wrapper.eq(BlogNote::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogNote::getTitle, value).or().like(BlogNote::getSummary, value));
        }
        Page<BlogNote> result = noteMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(note -> toVO(note, false, true)).toList(),
                result.getTotal(), page, pageSize);
    }

    public NoteVO publicDetailBySlug(String slug) {
        BlogNote note = noteMapper.selectOne(new LambdaQueryWrapper<BlogNote>().eq(BlogNote::getSlug, slug));
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "笔记不存在或未发布");
        }
        noteMapper.incrementViewCount(note.getId());
        note.setViewCount((note.getViewCount() == null ? 0 : note.getViewCount()) + 1);
        return toVO(note, true, true);
    }

    public PageResult<NoteVO> pageAdmin(long page, long pageSize, Integer status,
                                        Long categoryId, String keyword) {
        LambdaQueryWrapper<BlogNote> wrapper = new LambdaQueryWrapper<BlogNote>()
                .orderByDesc(BlogNote::getUpdateTime);
        if (status != null) {
            wrapper.eq(BlogNote::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(BlogNote::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogNote::getTitle, keyword.trim());
        }
        Page<BlogNote> result = noteMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(note -> toVO(note, false, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public NoteVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true, false);
    }

    @Transactional
    public NoteVO create(NoteRequest request) {
        validateCategory(request.getCategoryId());
        BlogNote note = new BlogNote();
        apply(note, request);
        note.setViewCount(0L);
        if (note.getStatus() == null) {
            note.setStatus(0);
        }
        if (note.getStatus() == 1) {
            note.setPublishTime(LocalDateTime.now());
        }
        noteMapper.insert(note);
        saveTags(note.getId(), request.getTagIds());
        syncLinks(note);
        resolveDanglingLinks(note);
        searchIndexService.syncNoteAfterCommit(note.getId());
        return toVO(note, true, false);
    }

    @Transactional
    public NoteVO update(Long id, NoteRequest request) {
        BlogNote note = getOrThrow(id);
        validateCategory(request.getCategoryId());
        apply(note, request);
        if (note.getStatus() != null && note.getStatus() == 1 && note.getPublishTime() == null) {
            note.setPublishTime(LocalDateTime.now());
        }
        noteMapper.updateById(note);
        saveTags(id, request.getTagIds());
        syncLinks(note);
        resolveDanglingLinks(note);
        searchIndexService.syncNoteAfterCommit(id);
        return toVO(note, true, false);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        noteTagMapper.delete(new LambdaQueryWrapper<BlogNoteTag>().eq(BlogNoteTag::getNoteId, id));
        noteLinkMapper.delete(new LambdaQueryWrapper<BlogNoteLink>().eq(BlogNoteLink::getSourceNoteId, id));
        noteLinkMapper.clearTarget(id);
        noteMapper.deleteById(id);
        searchIndexService.removeAfterCommit(SearchContentType.NOTE, id);
    }

    public void updateStatus(Long id, Integer status) {
        BlogNote note = getOrThrow(id);
        LambdaUpdateWrapper<BlogNote> wrapper = new LambdaUpdateWrapper<BlogNote>()
                .eq(BlogNote::getId, id)
                .set(BlogNote::getStatus, status);
        if (status == 1 && note.getPublishTime() == null) {
            wrapper.set(BlogNote::getPublishTime, LocalDateTime.now());
        }
        noteMapper.update(null, wrapper);
        searchIndexService.syncNoteAfterCommit(id);
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        if (!"NOTE".equals(category.getType())) {
            throw new BusinessException("请选择笔记分类");
        }
    }

    private void apply(BlogNote note, NoteRequest request) {
        note.setTitle(request.getTitle().trim());
        note.setSummary(request.getSummary() == null ? "" : request.getSummary());
        note.setContent(request.getContent() == null ? "" : request.getContent());
        note.setCategoryId(request.getCategoryId());
        note.setSeoTitle(request.getSeoTitle() == null ? "" : request.getSeoTitle());
        note.setSeoDescription(request.getSeoDescription() == null ? "" : request.getSeoDescription());
        note.setSeoKeywords(request.getSeoKeywords() == null ? "" : request.getSeoKeywords());
        if (request.getStatus() != null) {
            note.setStatus(request.getStatus());
        }
        if (note.getId() == null) {
            note.setSlug(SlugUtils.resolve(request.getSlug(), "note"));
        } else if (StringUtils.hasText(request.getSlug())) {
            note.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(note.getSlug(), note.getId());
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogNote> wrapper = new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogNote::getId, excludeId);
        }
        if (noteMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "笔记 Slug 已存在");
        }
    }

    private void saveTags(Long noteId, List<Long> tagIds) {
        noteTagMapper.delete(new LambdaQueryWrapper<BlogNoteTag>().eq(BlogNoteTag::getNoteId, noteId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        tagIds.stream().filter(Objects::nonNull).distinct().forEach(tagId -> {
            if (tagMapper.selectById(tagId) == null) {
                return;
            }
            BlogNoteTag relation = new BlogNoteTag();
            relation.setNoteId(noteId);
            relation.setTagId(tagId);
            noteTagMapper.insert(relation);
        });
    }

    private BlogNote getOrThrow(Long id) {
        BlogNote note = noteMapper.selectById(id);
        if (note == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "笔记不存在");
        }
        return note;
    }

    public NoteLinksVO publicLinksBySlug(String slug) {
        BlogNote note = noteMapper.selectOne(new LambdaQueryWrapper<BlogNote>().eq(BlogNote::getSlug, slug));
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "笔记不存在或未发布");
        }
        NoteLinksVO vo = new NoteLinksVO();
        List<NoteLinkVO> outgoing = buildWikiLinks(note.getId(), true);
        vo.setOutgoing(outgoing);
        vo.setUnresolved(outgoing.stream().filter(link -> !Boolean.TRUE.equals(link.getAccessible())).toList());

        List<BlogNoteLink> backlinkRows = noteLinkMapper.selectList(new LambdaQueryWrapper<BlogNoteLink>()
                .eq(BlogNoteLink::getTargetNoteId, note.getId())
                .orderByDesc(BlogNoteLink::getId));
        if (backlinkRows.isEmpty()) {
            vo.setBacklinks(List.of());
            return vo;
        }
        Set<Long> sourceIds = new HashSet<>();
        for (BlogNoteLink row : backlinkRows) {
            sourceIds.add(row.getSourceNoteId());
        }
        Map<Long, BlogNote> sources = loadNotes(sourceIds);
        List<NoteBacklinkVO> backlinks = new ArrayList<>();
        for (BlogNoteLink row : backlinkRows) {
            BlogNote source = sources.get(row.getSourceNoteId());
            if (source == null || source.getId().equals(note.getId())
                    || source.getStatus() == null || source.getStatus() != 1) {
                continue;
            }
            NoteBacklinkVO item = new NoteBacklinkVO();
            item.setSourceId(source.getId());
            item.setSourceSlug(source.getSlug());
            item.setSourceTitle(source.getTitle());
            item.setSourceSummary(source.getSummary());
            item.setAlias(row.getAlias());
            item.setHeading(row.getHeading());
            item.setContext(row.getContext());
            item.setPublishTime(source.getPublishTime());
            backlinks.add(item);
        }
        backlinks.sort(Comparator.comparing(NoteBacklinkVO::getPublishTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        vo.setBacklinks(backlinks);
        return vo;
    }

    public NoteGraphVO publicGraph(Long categoryId, Long tagId) {
        List<BlogNote> notes = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)
                .orderByDesc(BlogNote::getPublishTime)
                .orderByDesc(BlogNote::getId));
        Map<Long, BlogCategory> categories = new HashMap<>();
        for (BlogCategory category : categoryMapper.selectList(null)) {
            categories.put(category.getId(), category);
        }
        List<NoteGraphVO.Node> nodes = new ArrayList<>();
        Map<Long, NoteGraphVO.Node> nodeMap = new HashMap<>();
        Set<Long> included = new HashSet<>();
        for (BlogNote note : notes) {
            List<TagVO> tags = noteTagMapper.selectTagsByNoteId(note.getId()).stream().map(this::toTagVO).toList();
            if (categoryId != null && !categoryId.equals(note.getCategoryId())) {
                continue;
            }
            if (tagId != null && tags.stream().noneMatch(tag -> tagId.equals(tag.getId()))) {
                continue;
            }
            NoteGraphVO.Node node = new NoteGraphVO.Node();
            node.setId(note.getId());
            node.setSlug(note.getSlug());
            node.setTitle(note.getTitle());
            node.setSummary(note.getSummary());
            node.setCategoryId(note.getCategoryId());
            BlogCategory category = note.getCategoryId() == null ? null : categories.get(note.getCategoryId());
            node.setCategoryName(category == null ? null : category.getName());
            node.setTags(tags);
            node.setDegree(0);
            node.setViewCount(note.getViewCount());
            node.setPublishTime(note.getPublishTime());
            nodes.add(node);
            nodeMap.put(node.getId(), node);
            included.add(node.getId());
        }

        Map<String, NoteGraphVO.Edge> edgeMap = new LinkedHashMap<>();
        Map<Long, Set<Long>> neighbors = new HashMap<>();
        for (BlogNoteLink link : noteLinkMapper.selectList(null)) {
            Long source = link.getSourceNoteId();
            Long target = link.getTargetNoteId();
            if (source == null || target == null || source.equals(target)) {
                continue;
            }
            if (!included.contains(source) || !included.contains(target)) {
                continue;
            }
            long min = Math.min(source, target);
            long max = Math.max(source, target);
            String key = min + "-" + max;
            NoteGraphVO.Edge edge = edgeMap.get(key);
            if (edge == null) {
                edge = new NoteGraphVO.Edge();
                edge.setSource(source);
                edge.setTarget(target);
                edge.setWeight(1);
                edgeMap.put(key, edge);
                neighbors.computeIfAbsent(source, k -> new HashSet<>()).add(target);
                neighbors.computeIfAbsent(target, k -> new HashSet<>()).add(source);
            } else {
                edge.setWeight(edge.getWeight() + 1);
            }
        }
        for (NoteGraphVO.Node node : nodes) {
            node.setDegree(neighbors.getOrDefault(node.getId(), Set.of()).size());
        }
        NoteGraphVO vo = new NoteGraphVO();
        vo.setNodes(nodes);
        vo.setEdges(new ArrayList<>(edgeMap.values()));
        return vo;
    }

    @Transactional
    public int rebuildAllLinks() {
        noteLinkMapper.clearAll();
        List<BlogNote> notes = noteMapper.selectList(null);
        int count = 0;
        for (BlogNote note : notes) {
            count += syncLinks(note);
        }
        return count;
    }

    private int syncLinks(BlogNote note) {
        List<BlogNoteLink> previous = noteLinkMapper.selectList(new LambdaQueryWrapper<BlogNoteLink>()
                .eq(BlogNoteLink::getSourceNoteId, note.getId()));
        Map<String, Long> previousTargets = new HashMap<>();
        for (BlogNoteLink link : previous) {
            if (link.getTargetNoteId() != null) {
                previousTargets.putIfAbsent(normalizeTarget(link.getRawTarget()), link.getTargetNoteId());
            }
        }
        noteLinkMapper.delete(new LambdaQueryWrapper<BlogNoteLink>()
                .eq(BlogNoteLink::getSourceNoteId, note.getId()));
        List<WikiLinkParser.ParsedLink> parsed = WikiLinkParser.parse(note.getContent());
        int count = 0;
        for (WikiLinkParser.ParsedLink item : parsed) {
            Long targetId = resolveTargetId(item.rawTarget());
            if (targetId == null) {
                Long fallback = previousTargets.get(normalizeTarget(item.rawTarget()));
                if (fallback != null && noteMapper.selectById(fallback) != null) {
                    targetId = fallback;
                }
            }
            BlogNoteLink link = new BlogNoteLink();
            link.setSourceNoteId(note.getId());
            link.setTargetNoteId(targetId);
            link.setRawTarget(item.rawTarget());
            link.setHeading(item.heading());
            link.setAlias(item.alias());
            link.setContext(item.context());
            noteLinkMapper.insert(link);
            count++;
        }
        return count;
    }

    private void resolveDanglingLinks(BlogNote note) {
        List<BlogNoteLink> dangling = noteLinkMapper.selectList(new LambdaQueryWrapper<BlogNoteLink>()
                .isNull(BlogNoteLink::getTargetNoteId));
        if (dangling.isEmpty()) {
            return;
        }
        String slug = note.getSlug() == null ? "" : note.getSlug().trim().toLowerCase();
        String title = note.getTitle() == null ? "" : note.getTitle().trim().toLowerCase();
        for (BlogNoteLink link : dangling) {
            if (Objects.equals(link.getSourceNoteId(), note.getId())) {
                continue;
            }
            String raw = normalizeTarget(link.getRawTarget());
            boolean matched = (!slug.isEmpty() && raw.equals(slug)) || (!title.isEmpty() && raw.equals(title));
            if (matched) {
                link.setTargetNoteId(note.getId());
                noteLinkMapper.updateById(link);
            }
        }
    }

    private Long resolveTargetId(String rawTarget) {
        String value = rawTarget == null ? "" : rawTarget.trim();
        if (value.isEmpty()) {
            return null;
        }
        BlogNote bySlug = noteMapper.selectOne(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getSlug, value.toLowerCase())
                .last("LIMIT 1"));
        if (bySlug != null) {
            return bySlug.getId();
        }
        List<BlogNote> byTitle = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                .apply("LOWER(title) = {0}", value.toLowerCase())
                .orderByDesc(BlogNote::getStatus)
                .orderByDesc(BlogNote::getUpdateTime)
                .last("LIMIT 1"));
        return byTitle.isEmpty() ? null : byTitle.get(0).getId();
    }

    private String normalizeTarget(String rawTarget) {
        return rawTarget == null ? "" : rawTarget.trim().toLowerCase();
    }

    private List<NoteLinkVO> buildWikiLinks(Long noteId, boolean publicView) {
        List<BlogNoteLink> rows = noteLinkMapper.selectList(new LambdaQueryWrapper<BlogNoteLink>()
                .eq(BlogNoteLink::getSourceNoteId, noteId)
                .orderByAsc(BlogNoteLink::getId));
        if (rows.isEmpty()) {
            return List.of();
        }
        Set<Long> targetIds = new HashSet<>();
        for (BlogNoteLink row : rows) {
            if (row.getTargetNoteId() != null) {
                targetIds.add(row.getTargetNoteId());
            }
        }
        Map<Long, BlogNote> targets = loadNotes(targetIds);
        List<NoteLinkVO> result = new ArrayList<>();
        for (BlogNoteLink row : rows) {
            result.add(toLinkVO(row, targets.get(row.getTargetNoteId()), publicView));
        }
        return result;
    }

    private NoteLinkVO toLinkVO(BlogNoteLink link, BlogNote target, boolean publicView) {
        NoteLinkVO vo = new NoteLinkVO();
        vo.setRawTarget(link.getRawTarget());
        vo.setHeading(link.getHeading());
        vo.setAlias(link.getAlias());
        vo.setContext(link.getContext());
        boolean exists = target != null;
        boolean published = exists && target.getStatus() != null && target.getStatus() == 1;
        vo.setResolved(exists);
        vo.setAccessible(publicView ? published : exists);
        if (exists && (!publicView || published)) {
            vo.setTargetId(target.getId());
            vo.setTargetSlug(target.getSlug());
            vo.setTargetTitle(target.getTitle());
        }
        return vo;
    }

    private Map<Long, BlogNote> loadNotes(Collection<Long> ids) {
        Map<Long, BlogNote> result = new HashMap<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }
        for (BlogNote note : noteMapper.selectBatchIds(ids)) {
            result.put(note.getId(), note);
        }
        return result;
    }

    private NoteVO toVO(BlogNote note, boolean includeContent, boolean publicView) {
        NoteVO vo = new NoteVO();
        vo.setId(note.getId());
        vo.setTitle(note.getTitle());
        vo.setSlug(note.getSlug());
        vo.setSummary(note.getSummary());
        vo.setContent(includeContent ? note.getContent() : null);
        vo.setCategoryId(note.getCategoryId());
        if (note.getCategoryId() != null) {
            BlogCategory category = categoryMapper.selectById(note.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
                vo.setCategorySlug(category.getSlug());
            }
        }
        vo.setTags(noteTagMapper.selectTagsByNoteId(note.getId()).stream().map(this::toTagVO).toList());
        vo.setStatus(note.getStatus());
        vo.setViewCount(note.getViewCount());
        vo.setSeoTitle(note.getSeoTitle());
        vo.setSeoDescription(note.getSeoDescription());
        vo.setSeoKeywords(note.getSeoKeywords());
        vo.setPublishTime(note.getPublishTime());
        vo.setCreateTime(note.getCreateTime());
        vo.setUpdateTime(note.getUpdateTime());
        if (includeContent) {
            vo.setWikiLinks(buildWikiLinks(note.getId(), publicView));
        }
        return vo;
    }

    private TagVO toTagVO(BlogTag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setSlug(tag.getSlug());
        return vo;
    }
}
