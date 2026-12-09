package com.noframe.category.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.category.dto.CategoryRequest;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.category.vo.CategoryVO;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 分类服务。
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final BlogCategoryMapper categoryMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;

    public List<CategoryVO> listPublic(String type) {
        LambdaQueryWrapper<BlogCategory> wrapper = new LambdaQueryWrapper<BlogCategory>()
                .eq(BlogCategory::getStatus, 1)
                .orderByAsc(BlogCategory::getSort)
                .orderByAsc(BlogCategory::getId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(BlogCategory::getType, type);
        }
        return categoryMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public List<CategoryVO> listAll(String type) {
        LambdaQueryWrapper<BlogCategory> wrapper = new LambdaQueryWrapper<BlogCategory>()
                .orderByAsc(BlogCategory::getType)
                .orderByAsc(BlogCategory::getSort)
                .orderByAsc(BlogCategory::getId);
        if (StringUtils.hasText(type)) {
            wrapper.eq(BlogCategory::getType, type);
        }
        return categoryMapper.selectList(wrapper).stream().map(this::toVO).toList();
    }

    public CategoryVO create(CategoryRequest request) {
        BlogCategory category = new BlogCategory();
        apply(category, request);
        categoryMapper.insert(category);
        return toVO(category);
    }

    public CategoryVO update(Long id, CategoryRequest request) {
        BlogCategory category = getOrThrow(id);
        apply(category, request);
        ensureSlugUnique(category.getSlug(), id);
        categoryMapper.updateById(category);
        return toVO(category);
    }

    public void delete(Long id) {
        getOrThrow(id);
        long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getCategoryId, id));
        long noteCount = noteMapper.selectCount(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getCategoryId, id));
        if (articleCount + noteCount > 0) {
            throw new BusinessException("该分类下仍有内容，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    private void apply(BlogCategory category, CategoryRequest request) {
        category.setName(request.getName().trim());
        if (category.getId() == null) {
            category.setSlug(SlugUtils.resolve(request.getSlug(), "cat"));
        } else if (StringUtils.hasText(request.getSlug())) {
            category.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(category.getSlug(), category.getId());
        category.setDescription(request.getDescription() == null ? "" : request.getDescription());
        category.setType(request.getType());
        category.setSort(request.getSort() == null ? 0 : request.getSort());
        if (request.getStatus() != null) {
            category.setStatus(request.getStatus());
        } else if (category.getId() == null) {
            category.setStatus(1);
        }
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogCategory> wrapper = new LambdaQueryWrapper<BlogCategory>()
                .eq(BlogCategory::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogCategory::getId, excludeId);
        }
        if (categoryMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "分类 Slug 已存在");
        }
    }

    private BlogCategory getOrThrow(Long id) {
        BlogCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        return category;
    }

    public CategoryVO toVO(BlogCategory category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setName(category.getName());
        vo.setSlug(category.getSlug());
        vo.setDescription(category.getDescription());
        vo.setType(category.getType());
        vo.setSort(category.getSort());
        vo.setStatus(category.getStatus());
        return vo;
    }
}
