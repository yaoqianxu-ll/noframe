package com.noframe.statistics.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.comment.entity.BlogComment;
import com.noframe.comment.mapper.BlogCommentMapper;
import com.noframe.file.entity.SysFile;
import com.noframe.file.mapper.SysFileMapper;
import com.noframe.laboratory.entity.BlogLab;
import com.noframe.laboratory.mapper.BlogLabMapper;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.statistics.entity.BlogVisitLog;
import com.noframe.statistics.entity.SysOperationLog;
import com.noframe.statistics.mapper.BlogVisitLogMapper;
import com.noframe.statistics.mapper.SysOperationLogMapper;
import com.noframe.statistics.vo.DashboardVO;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营数据统计服务。
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final BlogArticleMapper articleMapper;
    private final BlogProjectMapper projectMapper;
    private final BlogLabMapper labMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogCommentMapper commentMapper;
    private final SysUserMapper userMapper;
    private final SysFileMapper fileMapper;
    private final BlogVisitLogMapper visitLogMapper;
    private final SysOperationLogMapper operationLogMapper;

    public DashboardVO overview() {
        DashboardVO vo = new DashboardVO();
        vo.setArticleCount(count(articleMapper.selectCount(null)));
        vo.setPublishedArticleCount(count(articleMapper.selectCount(
                new LambdaQueryWrapper<BlogArticle>().eq(BlogArticle::getStatus, 1))));
        vo.setProjectCount(count(projectMapper.selectCount(null)));
        vo.setLabCount(count(labMapper.selectCount(null)));
        vo.setNoteCount(count(noteMapper.selectCount(null)));
        vo.setUserCount(count(userMapper.selectCount(null)));
        vo.setCommentCount(count(commentMapper.selectCount(null)));
        vo.setPendingCommentCount(count(commentMapper.selectCount(
                new LambdaQueryWrapper<BlogComment>().eq(BlogComment::getStatus, 0))));
        vo.setFileCount(count(fileMapper.selectCount(null)));
        vo.setTotalVisits(count(visitLogMapper.selectCount(null)));
        vo.setTodayVisits(count(visitLogMapper.selectCount(
                new LambdaQueryWrapper<BlogVisitLog>().ge(BlogVisitLog::getCreateTime,
                        LocalDate.now().atStartOfDay()))));
        Map<String, Object> reading = articleMapper.selectReadingTotals();
        long readingCount = reading == null ? 0L : toLong(reading.get("readCount"));
        long totalReadSeconds = reading == null ? 0L : toLong(reading.get("totalSeconds"));
        long completeCount = reading == null ? 0L : toLong(reading.get("completeCount"));
        vo.setReadingCount(readingCount);
        vo.setAverageReadSeconds(readingCount > 0 ? (double) totalReadSeconds / readingCount : 0D);
        vo.setCompletionRate(readingCount > 0 ? completeCount * 100D / readingCount : 0D);

        vo.setVisitTrend(loadVisitTrend());
        vo.setArticleRanking(loadArticleRanking());
        vo.setContentDistribution(loadContentDistribution());
        vo.setRecentUsers(loadRecentUsers());
        vo.setRecentComments(loadRecentComments());
        vo.setRecentOperations(loadRecentOperations());
        return vo;
    }

    private List<DashboardVO.VisitTrendVO> loadVisitTrend() {
        LocalDate start = LocalDate.now().minusDays(13);
        List<Map<String, Object>> rows = visitLogMapper.selectDailyTrend(start.atStartOfDay());
        Map<String, Long> countMap = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object day = row.get("day");
            Object count = row.get("count");
            if (day != null) {
                countMap.put(day.toString(), count == null ? 0L : Long.parseLong(count.toString()));
            }
        }
        List<DashboardVO.VisitTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            String day = start.plusDays(i).toString();
            DashboardVO.VisitTrendVO item = new DashboardVO.VisitTrendVO();
            item.setDay(day);
            item.setCount(countMap.getOrDefault(day, 0L));
            trend.add(item);
        }
        return trend;
    }

    private List<DashboardVO.ArticleRankVO> loadArticleRanking() {
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .select(BlogArticle::getId, BlogArticle::getTitle, BlogArticle::getViewCount)
                .orderByDesc(BlogArticle::getViewCount)
                .last("LIMIT 5"));
        return articles.stream().map(article -> {
            DashboardVO.ArticleRankVO item = new DashboardVO.ArticleRankVO();
            item.setId(article.getId());
            item.setTitle(article.getTitle());
            item.setViewCount(article.getViewCount());
            return item;
        }).toList();
    }

    private List<DashboardVO.ContentStatVO> loadContentDistribution() {
        List<DashboardVO.ContentStatVO> list = new ArrayList<>();
        list.add(contentStat("文章", count(articleMapper.selectCount(
                new LambdaQueryWrapper<BlogArticle>().eq(BlogArticle::getStatus, 1)))));
        list.add(contentStat("作品", count(projectMapper.selectCount(
                new LambdaQueryWrapper<BlogProject>().eq(BlogProject::getStatus, 1)))));
        list.add(contentStat("实验", count(labMapper.selectCount(
                new LambdaQueryWrapper<BlogLab>().eq(BlogLab::getStatus, 1)))));
        list.add(contentStat("笔记", count(noteMapper.selectCount(
                new LambdaQueryWrapper<BlogNote>().eq(BlogNote::getStatus, 1)))));
        return list;
    }

    private DashboardVO.ContentStatVO contentStat(String name, long value) {
        DashboardVO.ContentStatVO item = new DashboardVO.ContentStatVO();
        item.setName(name);
        item.setValue(value);
        return item;
    }

    private List<DashboardVO.RecentUserVO> loadRecentUsers() {
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .orderByDesc(SysUser::getCreateTime)
                .last("LIMIT 5"));
        return users.stream().map(user -> {
            DashboardVO.RecentUserVO item = new DashboardVO.RecentUserVO();
            item.setId(user.getId());
            item.setNickname(user.getNickname());
            item.setEmail(user.getEmail());
            item.setCreateTime(user.getCreateTime());
            return item;
        }).toList();
    }

    private List<DashboardVO.RecentCommentVO> loadRecentComments() {
        List<BlogComment> comments = commentMapper.selectList(new LambdaQueryWrapper<BlogComment>()
                .orderByDesc(BlogComment::getCreateTime)
                .last("LIMIT 5"));
        return comments.stream().map(comment -> {
            DashboardVO.RecentCommentVO item = new DashboardVO.RecentCommentVO();
            item.setId(comment.getId());
            item.setContent(comment.getContent());
            item.setStatus(comment.getStatus());
            item.setCreateTime(comment.getCreateTime());
            BlogArticle article = articleMapper.selectById(comment.getArticleId());
            if (article != null) {
                item.setArticleTitle(article.getTitle());
            }
            SysUser user = userMapper.selectById(comment.getUserId());
            if (user != null) {
                item.setNickname(user.getNickname());
            }
            return item;
        }).toList();
    }

    private List<DashboardVO.RecentOperationVO> loadRecentOperations() {
        List<SysOperationLog> logs = operationLogMapper.selectList(
                new LambdaQueryWrapper<SysOperationLog>()
                        .orderByDesc(SysOperationLog::getCreateTime)
                        .last("LIMIT 5"));
        return logs.stream().map(log -> {
            DashboardVO.RecentOperationVO item = new DashboardVO.RecentOperationVO();
            item.setId(log.getId());
            item.setUsername(log.getUsername());
            item.setOperation(log.getOperation());
            item.setCreateTime(log.getCreateTime());
            return item;
        }).toList();
    }

    private long count(Long value) {
        return value == null ? 0L : value;
    }

    private long toLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }
}
