package com.noframe.statistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.statistics.mapper.PublicStatsMapper;
import com.noframe.statistics.util.MarkdownWordCounter;
import com.noframe.statistics.vo.PublicStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 公开数据面板：只聚合已发布内容，不暴露访客明细。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PublicStatsService {

    private static final Duration CACHE_TTL = Duration.ofMinutes(15);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter GENERATED_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogProjectMapper projectMapper;
    private final BlogLabMapper labMapper;
    private final PublicStatsMapper publicStatsMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PublicStatsVO overview() {
        return cached("overview", () -> {
            List<ContentItem> items = loadPublishedItems();
            return assemble(items, null, items);
        });
    }

    public PublicStatsVO annual(int year) {
        return cached("annual:" + year, () -> {
            List<ContentItem> all = loadPublishedItems();
            List<ContentItem> items = all.stream()
                    .filter(item -> item.date() != null && item.date().getYear() == year)
                    .toList();
            return assemble(items, year, all);
        });
    }

    private PublicStatsVO cached(String suffix, Supplier<PublicStatsVO> loader) {
        String key = "public:stats:" + suffix + ":v1";
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (StringUtils.hasText(json)) {
                return objectMapper.readValue(json, PublicStatsVO.class);
            }
        } catch (Exception e) {
            log.debug("读取公开统计缓存失败: {}", e.getMessage());
        }
        PublicStatsVO vo = loader.get();
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(vo), CACHE_TTL);
        } catch (Exception e) {
            log.debug("写入公开统计缓存失败: {}", e.getMessage());
        }
        return vo;
    }

    private PublicStatsVO assemble(List<ContentItem> items, Integer year, List<ContentItem> allItems) {
        PublicStatsVO vo = new PublicStatsVO();
        vo.setYear(year);
        vo.setTotals(totals(items));
        vo.setDays(dayStats(items));
        vo.setMonths(year == null ? monthStats(items) : annualMonthStats(items, year));
        vo.setTags(nameCounts(year == null
                ? publicStatsMapper.selectTagStats()
                : publicStatsMapper.selectTagStatsByYear(year)));
        vo.setCategories(nameCounts(year == null
                ? publicStatsMapper.selectCategoryStats()
                : publicStatsMapper.selectCategoryStatsByYear(year)));
        vo.setTopArticles(topArticles(items));
        vo.setStreak(streak(items, year));
        vo.setYears(distinctYears(allItems));
        List<ContentItem> dated = items.stream()
                .filter(item -> item.date() != null)
                .sorted(Comparator.comparing(ContentItem::date))
                .toList();
        if (!dated.isEmpty()) {
            vo.setFirstContent(brief(dated.get(0)));
            vo.setLastContent(brief(dated.get(dated.size() - 1)));
        }
        if (year == null) {
            vo.setReading(reading());
        }
        vo.setGeneratedAt(LocalDateTime.now().format(GENERATED_FORMAT));
        return vo;
    }

    private List<ContentItem> loadPublishedItems() {
        List<ContentItem> items = new ArrayList<>();

        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .select(BlogArticle::getId, BlogArticle::getTitle, BlogArticle::getSlug,
                        BlogArticle::getContent, BlogArticle::getCategoryId, BlogArticle::getViewCount,
                        BlogArticle::getPublishTime, BlogArticle::getCreateTime));
        for (BlogArticle article : articles) {
            items.add(new ContentItem("ARTICLE", article.getId(), article.getTitle(), article.getSlug(),
                    value(article.getViewCount()), MarkdownWordCounter.count(article.getContent()),
                    dateOf(article.getPublishTime(), article.getCreateTime())));
        }

        List<BlogNote> notes = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1)
                .select(BlogNote::getId, BlogNote::getTitle, BlogNote::getSlug,
                        BlogNote::getContent, BlogNote::getCategoryId, BlogNote::getViewCount,
                        BlogNote::getPublishTime, BlogNote::getCreateTime));
        for (BlogNote note : notes) {
            items.add(new ContentItem("NOTE", note.getId(), note.getTitle(), note.getSlug(),
                    value(note.getViewCount()), MarkdownWordCounter.count(note.getContent()),
                    dateOf(note.getPublishTime(), note.getCreateTime())));
        }

        List<BlogProject> projects = projectMapper.selectList(new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1)
                .select(BlogProject::getId, BlogProject::getTitle, BlogProject::getSlug,
                        BlogProject::getContent, BlogProject::getViewCount, BlogProject::getCreateTime));
        for (BlogProject project : projects) {
            items.add(new ContentItem("PROJECT", project.getId(), project.getTitle(), project.getSlug(),
                    value(project.getViewCount()), MarkdownWordCounter.count(project.getContent()),
                    dateOf(null, project.getCreateTime())));
        }

        List<BlogLab> labs = labMapper.selectList(new LambdaQueryWrapper<BlogLab>()
                .eq(BlogLab::getStatus, 1)
                .select(BlogLab::getId, BlogLab::getTitle, BlogLab::getSlug,
                        BlogLab::getContent, BlogLab::getViewCount, BlogLab::getCreateTime,
                        BlogLab::getCategory));
        for (BlogLab lab : labs) {
            items.add(new ContentItem("LAB", lab.getId(), lab.getTitle(), lab.getSlug(),
                    value(lab.getViewCount()), MarkdownWordCounter.count(lab.getContent()),
                    dateOf(null, lab.getCreateTime())));
        }

        return items;
    }

    private PublicStatsVO.Totals totals(List<ContentItem> items) {
        PublicStatsVO.Totals totals = new PublicStatsVO.Totals();
        int articles = 0;
        int notes = 0;
        int projects = 0;
        int labs = 0;
        long words = 0;
        long views = 0;
        for (ContentItem item : items) {
            switch (item.type()) {
                case "ARTICLE" -> articles++;
                case "NOTE" -> notes++;
                case "PROJECT" -> projects++;
                case "LAB" -> labs++;
                default -> {
                }
            }
            words += item.words();
            views += item.views();
        }
        totals.setArticles(articles);
        totals.setNotes(notes);
        totals.setProjects(projects);
        totals.setLabs(labs);
        totals.setWords(words);
        totals.setViews(views);
        return totals;
    }

    private List<PublicStatsVO.DayStat> dayStats(List<ContentItem> items) {
        Map<LocalDate, long[]> map = new TreeMap<>();
        for (ContentItem item : items) {
            if (item.date() == null) {
                continue;
            }
            long[] agg = map.computeIfAbsent(item.date(), key -> new long[2]);
            agg[0]++;
            agg[1] += item.words();
        }
        List<PublicStatsVO.DayStat> result = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> entry : map.entrySet()) {
            PublicStatsVO.DayStat stat = new PublicStatsVO.DayStat();
            stat.setDate(entry.getKey().format(DATE_FORMAT));
            stat.setCount((int) entry.getValue()[0]);
            stat.setWords(entry.getValue()[1]);
            result.add(stat);
        }
        return result;
    }

    private List<PublicStatsVO.MonthStat> monthStats(List<ContentItem> items) {
        Map<YearMonth, long[]> map = new TreeMap<>();
        for (ContentItem item : items) {
            if (item.date() == null) {
                continue;
            }
            YearMonth month = YearMonth.from(item.date());
            long[] agg = map.computeIfAbsent(month, key -> new long[2]);
            agg[0]++;
            agg[1] += item.words();
        }
        return toMonthStats(map);
    }

    private List<PublicStatsVO.MonthStat> annualMonthStats(List<ContentItem> items, int year) {
        Map<YearMonth, long[]> map = new TreeMap<>();
        for (int month = 1; month <= 12; month++) {
            map.put(YearMonth.of(year, month), new long[2]);
        }
        for (ContentItem item : items) {
            if (item.date() == null || item.date().getYear() != year) {
                continue;
            }
            long[] agg = map.computeIfAbsent(YearMonth.from(item.date()), key -> new long[2]);
            agg[0]++;
            agg[1] += item.words();
        }
        return toMonthStats(map);
    }

    private List<PublicStatsVO.MonthStat> toMonthStats(Map<YearMonth, long[]> map) {
        List<PublicStatsVO.MonthStat> result = new ArrayList<>();
        for (Map.Entry<YearMonth, long[]> entry : map.entrySet()) {
            PublicStatsVO.MonthStat stat = new PublicStatsVO.MonthStat();
            stat.setMonth(entry.getKey().format(MONTH_FORMAT));
            stat.setCount((int) entry.getValue()[0]);
            stat.setWords(entry.getValue()[1]);
            result.add(stat);
        }
        return result;
    }

    private List<PublicStatsVO.ContentBrief> topArticles(List<ContentItem> items) {
        return items.stream()
                .filter(item -> "ARTICLE".equals(item.type()))
                .sorted(Comparator.comparingLong(ContentItem::views).reversed())
                .limit(5)
                .map(this::brief)
                .toList();
    }

    private PublicStatsVO.ContentBrief brief(ContentItem item) {
        PublicStatsVO.ContentBrief brief = new PublicStatsVO.ContentBrief();
        brief.setType(item.type());
        brief.setId(item.id());
        brief.setTitle(item.title());
        brief.setSlug(item.slug());
        brief.setDate(item.date() == null ? null : item.date().format(DATE_FORMAT));
        brief.setWords((long) item.words());
        brief.setViews(item.views());
        return brief;
    }

    private PublicStatsVO.Streak streak(List<ContentItem> items, Integer year) {
        Set<LocalDate> days = items.stream()
                .map(ContentItem::date)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(TreeSet::new));
        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            if (previous != null && day.equals(previous.plusDays(1))) {
                run++;
            } else {
                run = 1;
            }
            longest = Math.max(longest, run);
            previous = day;
        }
        int current = 0;
        if (year == null || year == LocalDate.now().getYear()) {
            LocalDate cursor = LocalDate.now();
            if (!days.contains(cursor)) {
                cursor = cursor.minusDays(1);
            }
            while (days.contains(cursor)) {
                current++;
                cursor = cursor.minusDays(1);
            }
        }
        PublicStatsVO.Streak streak = new PublicStatsVO.Streak();
        streak.setCurrent(current);
        streak.setLongest(longest);
        return streak;
    }

    private List<Integer> distinctYears(List<ContentItem> items) {
        Set<Integer> years = new TreeSet<>(Comparator.reverseOrder());
        for (ContentItem item : items) {
            if (item.date() != null) {
                years.add(item.date().getYear());
            }
        }
        years.add(LocalDate.now().getYear());
        return new ArrayList<>(years);
    }

    private PublicStatsVO.Reading reading() {
        Map<String, Object> row = articleMapper.selectReadingTotals();
        long readCount = row == null ? 0L : toLong(row.get("readCount"));
        long totalSeconds = row == null ? 0L : toLong(row.get("totalSeconds"));
        long completeCount = row == null ? 0L : toLong(row.get("completeCount"));
        PublicStatsVO.Reading reading = new PublicStatsVO.Reading();
        reading.setReadCount(readCount);
        reading.setAverageSeconds(readCount == 0 ? 0D : (double) totalSeconds / readCount);
        reading.setCompletionRate(readCount == 0 ? 0D : completeCount * 100D / readCount);
        return reading;
    }

    private List<PublicStatsVO.NameCount> nameCounts(List<Map<String, Object>> rows) {
        List<PublicStatsVO.NameCount> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            PublicStatsVO.NameCount item = new PublicStatsVO.NameCount();
            item.setName(String.valueOf(row.get("name")));
            item.setCount(toLong(row.get("cnt")));
            result.add(item);
        }
        return result;
    }

    private LocalDate dateOf(LocalDateTime publishTime, LocalDateTime createTime) {
        LocalDateTime value = publishTime != null ? publishTime : createTime;
        return value == null ? null : value.toLocalDate();
    }

    private long value(Long value) {
        return value == null ? 0L : value;
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private record ContentItem(String type, Long id, String title, String slug,
                               long views, int words, LocalDate date) {
    }
}
