package com.noframe.article.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.dto.ArticleRequest;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleTag;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.article.vo.ArticleVO;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 文章服务：前台读取与后台内容维护。
 */
@Service
@RequiredArgsConstructor
public class ArticleService {

    private final BlogArticleMapper articleMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogTagMapper tagMapper;
    private final BlogCategoryMapper categoryMapper;
    private final SysUserMapper userMapper;

    public PageResult<ArticleVO> pagePublic(long page, long pageSize, Long categoryId, Long tagId,
                                            String keyword, Boolean recommend) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1);
        if (categoryId != null) {
            wrapper.eq(BlogArticle::getCategoryId, categoryId);
        }
        if (recommend != null) {
            wrapper.eq(BlogArticle::getIsRecommend, recommend ? 1 : 0);
        }
        if (StringUtils.hasText(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> w.like(BlogArticle::getTitle, value).or().like(BlogArticle::getSummary, value));
        }
        if (tagId != null) {
            List<Long> ids = articleTagMapper.selectArticleIdsByTagId(tagId);
            if (ids.isEmpty()) {
                return PageResult.of(List.of(), 0, page, pageSize);
            }
            wrapper.in(BlogArticle::getId, ids);
        }
        wrapper.orderByDesc(BlogArticle::getIsTop)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId);
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(article -> toVO(article, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public PageResult<ArticleVO> searchPublic(long page, long pageSize, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return PageResult.of(List.of(), 0, page, pageSize);
        }
        return pagePublic(page, pageSize, null, null, keyword, null);
    }

    public ArticleVO publicDetailById(Long id) {
        BlogArticle article = getOrThrow(id);
        if (article.getStatus() == null || article.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        increaseViewCount(id);
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        return toVO(article, true);
    }

    public ArticleVO publicDetailBySlug(String slug) {
        BlogArticle article = articleMapper.selectOne(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug));
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或未发布");
        }
        increaseViewCount(article.getId());
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        return toVO(article, true);
    }

    public PageResult<ArticleVO> pageAdmin(long page, long pageSize, Integer status,
                                           Long categoryId, String keyword) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .orderByDesc(BlogArticle::getUpdateTime)
                .orderByDesc(BlogArticle::getId);
        if (status != null) {
            wrapper.eq(BlogArticle::getStatus, status);
        }
        if (categoryId != null) {
            wrapper.eq(BlogArticle::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(BlogArticle::getTitle, keyword.trim());
        }
        Page<BlogArticle> result = articleMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(article -> toVO(article, false)).toList(),
                result.getTotal(), page, pageSize);
    }

    public ArticleVO adminDetail(Long id) {
        return toVO(getOrThrow(id), true);
    }

    /**
     * 其他业务（收藏列表等）复用文章摘要映射。
     */
    public ArticleVO toSummary(com.noframe.article.entity.BlogArticle article) {
        return toVO(article, false);
    }

    @Transactional
    public ArticleVO create(ArticleRequest request, Long authorId) {
        validateCategory(request.getCategoryId());
        BlogArticle article = new BlogArticle();
        applyRequest(article, request);
        article.setAuthorId(authorId);
        article.setViewCount(0L);
        article.setLikeCount(0L);
        article.setFavoriteCount(0L);
        article.setCommentCount(0L);
        if (article.getStatus() == null) {
            article.setStatus(0);
        }
        if (article.getStatus() == 1) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.insert(article);
        saveTags(article.getId(), request.getTagIds());
        return toVO(article, true);
    }

    @Transactional
    public ArticleVO update(Long id, ArticleRequest request) {
        BlogArticle article = getOrThrow(id);
        validateCategory(request.getCategoryId());
        applyRequest(article, request);
        if (article.getStatus() != null && article.getStatus() == 1 && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        articleMapper.updateById(article);
        saveTags(id, request.getTagIds());
        return toVO(article, true);
    }

    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        articleTagMapper.delete(new LambdaQueryWrapper<BlogArticleTag>().eq(BlogArticleTag::getArticleId, id));
        articleMapper.deleteById(id);
    }

    public void updateStatus(Long id, Integer status) {
        BlogArticle article = getOrThrow(id);
        LambdaUpdateWrapper<BlogArticle> wrapper = new LambdaUpdateWrapper<BlogArticle>()
                .eq(BlogArticle::getId, id)
                .set(BlogArticle::getStatus, status);
        if (status == 1 && article.getPublishTime() == null) {
            wrapper.set(BlogArticle::getPublishTime, LocalDateTime.now());
        }
        articleMapper.update(null, wrapper);
    }

    private void increaseViewCount(Long id) {
        articleMapper.incrementViewCount(id);
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        BlogCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        if (!"ARTICLE".equals(category.getType())) {
            throw new BusinessException("请选择文章分类");
        }
    }

    private void applyRequest(BlogArticle article, ArticleRequest request) {
        article.setTitle(request.getTitle().trim());
        article.setSubtitle(request.getSubtitle() == null ? "" : request.getSubtitle());
        article.setCover(request.getCover() == null ? "" : request.getCover());
        article.setSummary(request.getSummary() == null ? "" : request.getSummary());
        article.setContent(request.getContent() == null ? "" : request.getContent());
        article.setCategoryId(request.getCategoryId());
        article.setIsTop(request.getIsTop() == null ? 0 : request.getIsTop());
        article.setIsRecommend(request.getIsRecommend() == null ? 0 : request.getIsRecommend());
        article.setSeoTitle(request.getSeoTitle() == null ? "" : request.getSeoTitle());
        article.setSeoDescription(request.getSeoDescription() == null ? "" : request.getSeoDescription());
        article.setSeoKeywords(request.getSeoKeywords() == null ? "" : request.getSeoKeywords());
        if (request.getStatus() != null) {
            article.setStatus(request.getStatus());
        }
        if (article.getId() == null) {
            article.setSlug(SlugUtils.resolve(request.getSlug(), "post"));
        } else if (StringUtils.hasText(request.getSlug())) {
            article.setSlug(request.getSlug().trim().toLowerCase());
        }
        ensureSlugUnique(article.getSlug(), article.getId());
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogArticle> wrapper = new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogArticle::getId, excludeId);
        }
        if (articleMapper.exists(wrapper)) {
            throw new BusinessException(ResultCode.CONFLICT, "文章 Slug 已存在");
        }
    }

    private void saveTags(Long articleId, List<Long> tagIds) {
        articleTagMapper.delete(new LambdaQueryWrapper<BlogArticleTag>()
                .eq(BlogArticleTag::getArticleId, articleId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        tagIds.stream().filter(Objects::nonNull).distinct().forEach(tagId -> {
            if (tagMapper.selectById(tagId) == null) {
                return;
            }
            BlogArticleTag relation = new BlogArticleTag();
            relation.setArticleId(articleId);
            relation.setTagId(tagId);
            articleTagMapper.insert(relation);
        });
    }

    private BlogArticle getOrThrow(Long id) {
        BlogArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private ArticleVO toVO(BlogArticle article, boolean includeContent) {
        ArticleVO vo = new ArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setSubtitle(article.getSubtitle());
        vo.setSlug(article.getSlug());
        vo.setCover(article.getCover());
        vo.setSummary(article.getSummary());
        vo.setContent(includeContent ? article.getContent() : null);
        vo.setCategoryId(article.getCategoryId());
        if (article.getCategoryId() != null) {
            BlogCategory category = categoryMapper.selectById(article.getCategoryId());
            if (category != null) {
                vo.setCategoryName(category.getName());
                vo.setCategorySlug(category.getSlug());
            }
        }
        vo.setTags(articleTagMapper.selectTagsByArticleId(article.getId()).stream().map(this::toTagVO).toList());
        if (article.getAuthorId() != null) {
            SysUser author = userMapper.selectById(article.getAuthorId());
            if (author != null) {
                vo.setAuthorId(author.getId());
                vo.setAuthorNickname(author.getNickname());
                vo.setAuthorAvatar(author.getAvatar());
            }
        }
        vo.setStatus(article.getStatus());
        vo.setIsTop(article.getIsTop());
        vo.setIsRecommend(article.getIsRecommend());
        vo.setViewCount(article.getViewCount());
        vo.setLikeCount(article.getLikeCount());
        vo.setFavoriteCount(article.getFavoriteCount());
        vo.setCommentCount(article.getCommentCount());
        vo.setSeoTitle(article.getSeoTitle());
        vo.setSeoDescription(article.getSeoDescription());
        vo.setSeoKeywords(article.getSeoKeywords());
        vo.setPublishTime(article.getPublishTime());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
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
