package com.noframe.series.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.ResultCode;
import com.noframe.common.util.SlugUtils;
import com.noframe.series.dto.SeriesRequest;
import com.noframe.series.entity.BlogSeries;
import com.noframe.series.mapper.BlogSeriesMapper;
import com.noframe.series.vo.SeriesArticleVO;
import com.noframe.series.vo.SeriesDetailVO;
import com.noframe.series.vo.SeriesVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * 专栏（文章系列）服务。
 */
@Service
@RequiredArgsConstructor
public class SeriesService {

    private final BlogSeriesMapper seriesMapper;
    private final BlogArticleMapper articleMapper;

    /**
     * 前台专栏列表：仅展示状态为 1 的专栏。
     */
    public List<SeriesVO> listPublic() {
        return seriesMapper.selectList(new LambdaQueryWrapper<BlogSeries>()
                        .eq(BlogSeries::getStatus, 1)
                        .orderByAsc(BlogSeries::getSort)
                        .orderByAsc(BlogSeries::getId))
                .stream().map(this::toVO).toList();
    }

    /**
     * 前台专栏详情：按 Slug 查询，包含该专栏下已发布文章。
     */
    public SeriesDetailVO detailBySlug(String slug) {
        BlogSeries series = seriesMapper.selectOne(new LambdaQueryWrapper<BlogSeries>()
                .eq(BlogSeries::getSlug, slug)
                .eq(BlogSeries::getStatus, 1)
                .last("LIMIT 1"));
        if (series == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "专栏不存在");
        }
        List<SeriesArticleVO> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                        .eq(BlogArticle::getSeriesId, series.getId())
                        .eq(BlogArticle::getStatus, 1)
                        .eq(BlogArticle::getReviewStatus, 2)
                        .orderByAsc(BlogArticle::getSeriesSort)
                        .orderByAsc(BlogArticle::getId))
                .stream().map(this::toArticleVO).toList();
        SeriesDetailVO detail = new SeriesDetailVO();
        detail.setSeries(toVO(series));
        detail.setArticles(articles);
        return detail;
    }

    /**
     * 后台专栏列表：包含隐藏的专栏。
     */
    public List<SeriesVO> listAdmin() {
        return seriesMapper.selectList(new LambdaQueryWrapper<BlogSeries>()
                        .orderByAsc(BlogSeries::getSort)
                        .orderByAsc(BlogSeries::getId))
                .stream().map(this::toVO).toList();
    }

    @Transactional
    public SeriesVO create(SeriesRequest request) {
        BlogSeries series = new BlogSeries();
        series.setTitle(request.getTitle().trim());
        series.setDescription(request.getDescription() == null ? "" : request.getDescription());
        series.setCover(request.getCover() == null ? "" : request.getCover());
        series.setSort(request.getSort() == null ? 0 : request.getSort());
        series.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        if (StringUtils.hasText(request.getSlug())) {
            series.setSlug(request.getSlug().trim().toLowerCase(Locale.ROOT));
            ensureSlugUnique(series.getSlug(), null);
        } else {
            // 未填写 Slug 时按标题生成，并自动追加后缀保证唯一
            series.setSlug(generateUniqueSlug(request.getTitle()));
        }
        seriesMapper.insert(series);
        return toVO(series);
    }

    @Transactional
    public SeriesVO update(Long id, SeriesRequest request) {
        BlogSeries series = getOrThrow(id);
        series.setTitle(request.getTitle().trim());
        series.setDescription(request.getDescription() == null ? "" : request.getDescription());
        series.setCover(request.getCover() == null ? "" : request.getCover());
        if (request.getSort() != null) {
            series.setSort(request.getSort());
        }
        if (request.getStatus() != null) {
            series.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getSlug())) {
            series.setSlug(request.getSlug().trim().toLowerCase(Locale.ROOT));
            ensureSlugUnique(series.getSlug(), id);
        }
        seriesMapper.updateById(series);
        return toVO(series);
    }

    /**
     * 删除专栏：先把专栏内文章从专栏中移除，再删除专栏本身。
     */
    @Transactional
    public void delete(Long id) {
        getOrThrow(id);
        articleMapper.update(null, new LambdaUpdateWrapper<BlogArticle>()
                .eq(BlogArticle::getSeriesId, id)
                .set(BlogArticle::getSeriesId, null)
                .set(BlogArticle::getSeriesSort, 0));
        seriesMapper.deleteById(id);
    }

    private BlogSeries getOrThrow(Long id) {
        BlogSeries series = seriesMapper.selectById(id);
        if (series == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "专栏不存在");
        }
        return series;
    }

    private void ensureSlugUnique(String slug, Long excludeId) {
        if (slugExists(slug, excludeId)) {
            throw new BusinessException(ResultCode.CONFLICT, "专栏 Slug 已存在");
        }
    }

    private boolean slugExists(String slug, Long excludeId) {
        LambdaQueryWrapper<BlogSeries> wrapper = new LambdaQueryWrapper<BlogSeries>()
                .eq(BlogSeries::getSlug, slug);
        if (excludeId != null) {
            wrapper.ne(BlogSeries::getId, excludeId);
        }
        return seriesMapper.exists(wrapper);
    }

    /**
     * 由标题生成唯一 Slug：仅保留小写字母与数字，中文标题退化为时间戳后缀。
     */
    private String generateUniqueSlug(String title) {
        String base = slugify(title);
        if (!StringUtils.hasText(base)) {
            base = "series";
        }
        String candidate = base;
        for (int index = 2; index <= 100; index++) {
            if (!slugExists(candidate, null)) {
                return candidate;
            }
            candidate = base + "-" + index;
        }
        return SlugUtils.resolve(null, "series");
    }

    private String slugify(String title) {
        if (!StringUtils.hasText(title)) {
            return "";
        }
        String slug = title.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > 80) {
            slug = slug.substring(0, 80).replaceAll("-+$", "");
        }
        return slug;
    }

    /**
     * 统计专栏下已发布的文章数（status=1 且 reviewStatus=2）。
     */
    private long countPublished(Long seriesId) {
        return articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getSeriesId, seriesId)
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2));
    }

    private SeriesVO toVO(BlogSeries series) {
        SeriesVO vo = new SeriesVO();
        vo.setId(series.getId());
        vo.setTitle(series.getTitle());
        vo.setSlug(series.getSlug());
        vo.setDescription(series.getDescription());
        vo.setCover(series.getCover());
        vo.setSort(series.getSort());
        vo.setStatus(series.getStatus());
        vo.setArticleCount(countPublished(series.getId()));
        vo.setCreateTime(series.getCreateTime());
        return vo;
    }

    private SeriesArticleVO toArticleVO(BlogArticle article) {
        SeriesArticleVO vo = new SeriesArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setSlug(article.getSlug());
        vo.setSummary(article.getSummary());
        vo.setCover(article.getCover());
        vo.setPublishTime(article.getPublishTime());
        vo.setViewCount(article.getViewCount());
        vo.setSeriesSort(article.getSeriesSort());
        return vo;
    }
}
