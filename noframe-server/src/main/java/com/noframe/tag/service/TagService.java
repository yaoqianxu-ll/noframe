package com.noframe.tag.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.note.mapper.BlogNoteTagMapper;
import com.noframe.project.mapper.BlogProjectTagMapper;
import com.noframe.tag.dto.TagRequest;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 标签服务。
 */
@Service
@RequiredArgsConstructor
public class TagService {

    private final BlogTagMapper tagMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogProjectTagMapper projectTagMapper;
    private final BlogNoteTagMapper noteTagMapper;

    public List<TagVO> listAll() {
        return tagMapper.selectList(new LambdaQueryWrapper<BlogTag>().orderByAsc(BlogTag::getId))
                .stream().map(this::toVO).toList();
    }

    public TagVO create(TagRequest request) {
        BlogTag tag = new BlogTag();
        tag.setName(request.getName().trim());
        tag.setSlug(SlugUtils.resolve(request.getSlug(), "tag"));
        ensureSlugUnique(tag.getSlug(), null);
        tagMapper.insert(tag);
        return toVO(tag);
    }

    public TagVO update(Long id, TagRequest request) {
        BlogTag tag = getOrThrow(id);
        tag.setName(request.getName().trim());
        if (StringUtils.hasText(request.getSlug())) {
            tag.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(tag.getSlug(), id);
        tagMapper.updateById(tag);
        return toVO(tag);
    }

    public void delete(Long id) {
        getOrThrow(id);
        long references = articleTagMapper.selectCount(new LambdaQueryWrapper<com.noframe.article.entity.BlogArticleTag>()
                        .eq(com.noframe.article.entity.BlogArticleTag::getTagId, id))
                + projectTagMapper.selectCount(new LambdaQueryWrapper<com.noframe.project.entity.BlogProjectTag>()
                        .eq(com.noframe.project.entity.BlogProjectTag::getTagId, id))
                + noteTagMapper.selectCount(new LambdaQueryWrapper<com.noframe.note.entity.BlogNoteTag>()
                        .eq(com.noframe.note.entity.BlogNoteTag::getTagId, id));
        if (references > 0) {
            throw new BusinessException("该标签已被 " + references + " 处内容使用，无法删除");
        }
        tagMapper.deleteById(id);
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogTag> wrapper = new LambdaQueryWrapper<BlogTag>().eq(BlogTag::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogTag::getId, excludeId);
        }
        if (tagMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "标签 Slug 已存在");
        }
    }

    private BlogTag getOrThrow(Long id) {
        BlogTag tag = tagMapper.selectById(id);
        if (tag == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "标签不存在");
        }
        return tag;
    }

    public TagVO toVO(BlogTag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setSlug(tag.getSlug());
        return vo;
    }
}
