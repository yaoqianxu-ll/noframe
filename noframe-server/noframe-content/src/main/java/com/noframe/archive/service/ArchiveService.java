package com.noframe.archive.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.archive.vo.ArchiveItemVO;
import com.noframe.archive.vo.ArchiveMonthVO;
import com.noframe.archive.vo.ArchiveYearVO;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.entity.BlogArticleTag;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.article.mapper.BlogArticleTagMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import com.noframe.tag.entity.BlogTag;
import com.noframe.tag.mapper.BlogTagMapper;
import com.noframe.tag.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 文章归档服务：按年、月分组输出已发布文章的时间线。
 */
@Service
@RequiredArgsConstructor
public class ArchiveService {

    private final BlogArticleMapper articleMapper;
    private final BlogCategoryMapper categoryMapper;
    private final BlogArticleTagMapper articleTagMapper;
    private final BlogTagMapper tagMapper;

    /**
     * 归档时间线：仅包含已发布（status=1 且 reviewStatus=2）且有发布时间的文章，
     * 年份与月份均按发布时间倒序排列。
     */
    public List<ArchiveYearVO> archive() {
        // 只取归档需要的列，避免把文章正文一起查出来
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .select(BlogArticle::getId, BlogArticle::getTitle, BlogArticle::getSlug,
                        BlogArticle::getPublishTime, BlogArticle::getCategoryId)
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .isNotNull(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getPublishTime)
                .orderByDesc(BlogArticle::getId));
        if (articles.isEmpty()) {
            return List.of();
        }

        // 批量查询分类名称，避免逐条查询
        Map<Long, String> categoryNames = loadCategoryNames(articles);
        // 批量加载标签，避免 N+1 查询
        Map<Long, List<TagVO>> tagsByArticle = loadTags(articles);

        // LinkedHashMap 依插入顺序输出，文章已按发布时间倒序，因此年月自然为降序
        Map<Integer, Map<Integer, List<ArchiveItemVO>>> grouped = new LinkedHashMap<>();
        Map<Integer, Long> yearCounts = new HashMap<>();
        for (BlogArticle article : articles) {
            Integer year = article.getPublishTime().getYear();
            Integer month = article.getPublishTime().getMonthValue();
            ArchiveItemVO item = new ArchiveItemVO();
            item.setId(article.getId());
            item.setTitle(article.getTitle());
            item.setSlug(article.getSlug());
            item.setPublishTime(article.getPublishTime());
            item.setCategoryName(categoryNames.getOrDefault(article.getCategoryId(), ""));
            item.setCategoryId(article.getCategoryId());
            item.setTags(tagsByArticle.getOrDefault(article.getId(), List.of()));
            grouped.computeIfAbsent(year, key -> new LinkedHashMap<>())
                    .computeIfAbsent(month, key -> new ArrayList<>())
                    .add(item);
            yearCounts.merge(year, 1L, Long::sum);
        }

        List<ArchiveYearVO> years = new ArrayList<>(grouped.size());
        for (Map.Entry<Integer, Map<Integer, List<ArchiveItemVO>>> yearEntry : grouped.entrySet()) {
            ArchiveYearVO yearVO = new ArchiveYearVO();
            yearVO.setYear(yearEntry.getKey());
            yearVO.setCount(yearCounts.getOrDefault(yearEntry.getKey(), 0L));
            List<ArchiveMonthVO> months = new ArrayList<>(yearEntry.getValue().size());
            for (Map.Entry<Integer, List<ArchiveItemVO>> monthEntry : yearEntry.getValue().entrySet()) {
                ArchiveMonthVO monthVO = new ArchiveMonthVO();
                monthVO.setMonth(monthEntry.getKey());
                monthVO.setArticles(monthEntry.getValue());
                monthVO.setCount(monthEntry.getValue().size());
                months.add(monthVO);
            }
            yearVO.setMonths(months);
            years.add(yearVO);
        }
        return years;
    }

    /**
     * 批量加载归档文章涉及到的分类名称。
     */
    private Map<Long, String> loadCategoryNames(List<BlogArticle> articles) {
        List<Long> categoryIds = articles.stream()
                .map(BlogArticle::getCategoryId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (categoryIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> names = new HashMap<>();
        for (BlogCategory category : categoryMapper.selectList(new LambdaQueryWrapper<BlogCategory>()
                .select(BlogCategory::getId, BlogCategory::getName)
                .in(BlogCategory::getId, categoryIds))) {
            names.put(category.getId(), category.getName() == null ? "" : category.getName());
        }
        return names;
    }

    /**
     * 批量加载归档文章涉及到的标签，按 articleId 分组返回，避免 N+1 查询。
     * 无标签的文章不会出现在返回 Map 中，调用方以空列表兜底。
     */
    private Map<Long, List<TagVO>> loadTags(List<BlogArticle> articles) {
        List<Long> articleIds = articles.stream()
                .map(BlogArticle::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (articleIds.isEmpty()) {
            return Map.of();
        }
        // 一次性查出这些文章的所有标签关联
        List<BlogArticleTag> relations = articleTagMapper.selectList(new LambdaQueryWrapper<BlogArticleTag>()
                .select(BlogArticleTag::getArticleId, BlogArticleTag::getTagId)
                .in(BlogArticleTag::getArticleId, articleIds));
        if (relations.isEmpty()) {
            return Map.of();
        }
        // 批量查询标签详情
        List<Long> tagIds = relations.stream()
                .map(BlogArticleTag::getTagId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, BlogTag> tagMap = new HashMap<>();
        if (!tagIds.isEmpty()) {
            for (BlogTag tag : tagMapper.selectList(new LambdaQueryWrapper<BlogTag>()
                    .select(BlogTag::getId, BlogTag::getName, BlogTag::getSlug)
                    .in(BlogTag::getId, tagIds))) {
                tagMap.put(tag.getId(), tag);
            }
        }
        // 先按 articleId 汇总去重后的 tagId（LinkedHashSet 保序且去重）
        Map<Long, LinkedHashSet<Long>> articleTagIds = new HashMap<>();
        for (BlogArticleTag relation : relations) {
            if (relation.getArticleId() == null || relation.getTagId() == null) {
                continue;
            }
            articleTagIds.computeIfAbsent(relation.getArticleId(), key -> new LinkedHashSet<>())
                    .add(relation.getTagId());
        }
        // 组装每个文章的标签列表
        Map<Long, List<TagVO>> tagsByArticle = new HashMap<>();
        for (Map.Entry<Long, LinkedHashSet<Long>> entry : articleTagIds.entrySet()) {
            List<TagVO> tags = new ArrayList<>(entry.getValue().size());
            for (Long tagId : entry.getValue()) {
                BlogTag tag = tagMap.get(tagId);
                if (tag == null) {
                    continue;
                }
                TagVO tagVO = new TagVO();
                tagVO.setId(tag.getId());
                tagVO.setName(tag.getName());
                tagVO.setSlug(tag.getSlug());
                tags.add(tagVO);
            }
            tagsByArticle.put(entry.getKey(), tags);
        }
        return tagsByArticle;
    }
}
