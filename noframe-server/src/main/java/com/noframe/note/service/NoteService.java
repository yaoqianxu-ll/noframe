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
import com.noframe.note.entity.BlogNoteTag;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.note.mapper.BlogNoteTagMapper;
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
import java.util.List;
import java.util.Objects;

/**
 * 知识笔记服务。
 */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final BlogNoteMapper noteMapper;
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
        return PageResult.of(result.getRecords().stream().map(note -> toVO(note, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public NoteVO publicDetailBySlug(String slug) {
        BlogNote note = noteMapper.selectOne(new LambdaQueryWrapper<BlogNote>().eq(BlogNote::getSlug, slug));
        if (note == null || note.getStatus() == null || note.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "笔记不存在或未发布");
        }
        noteMapper.incrementViewCount(note.getId());
        note.setViewCount((note.getViewCount() == null ? 0 : note.getViewCount()) + 1);
        return toVO(note, true);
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
        return PageResult.of(result.getRecords().stream().map(note -> toVO(note, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public NoteVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true);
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
        searchIndexService.syncNoteAfterCommit(note.getId());
        return toVO(note, true);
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
        searchIndexService.syncNoteAfterCommit(id);
        return toVO(note, true);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        noteTagMapper.delete(new LambdaQueryWrapper<BlogNoteTag>().eq(BlogNoteTag::getNoteId, id));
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

    private NoteVO toVO(BlogNote note, boolean includeContent) {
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
