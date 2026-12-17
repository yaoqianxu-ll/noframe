package com.noframe.archive.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.archive.vo.ArchiveItemVO;
import com.noframe.archive.vo.ArchiveMonthVO;
import com.noframe.archive.vo.ArchiveYearVO;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.category.entity.BlogCategory;
import com.noframe.category.mapper.BlogCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
}
