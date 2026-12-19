package com.noframe.digest.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.auth.entity.SysLoginLog;
import com.noframe.auth.mapper.SysLoginLogMapper;
import com.noframe.auth.service.EmailSender;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.comment.entity.BlogComment;
import com.noframe.comment.mapper.BlogCommentMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.digest.entity.SysDailyDigest;
import com.noframe.digest.mapper.DailyDigestPendingMapper;
import com.noframe.digest.mapper.SysDailyDigestMapper;
import com.noframe.digest.service.DigestSettingsService.DigestSettings;
import com.noframe.digest.util.DigestContentRenderer;
import com.noframe.digest.vo.DailyDigestDetailVO;
import com.noframe.digest.vo.DailyDigestVO;
import com.noframe.digest.vo.DigestTopArticleVO;
import com.noframe.notification.service.AdminNotificationService;
import com.noframe.statistics.entity.SysOperationLog;
import com.noframe.statistics.mapper.BlogVisitLogMapper;
import com.noframe.statistics.mapper.SysOperationLogMapper;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import com.noframe.user.mapper.SysUserRoleMapper;
import com.noframe.webmention.entity.BlogWebmention;
import com.noframe.webmention.mapper.BlogWebmentionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 站长日报服务：统计当日访问 / 热门文章 / 待审内容 / 异常数，生成 HTML 日报，
 * 向管理员发送站内通知与邮件，并按配置的时间每日自动生成。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyDigestService {

    /** 站内通知类型 */
    private static final String NOTIFY_TYPE = "DAILY_DIGEST";
    /** 通知业务类型 */
    private static final String NOTIFY_BIZ_TYPE = "DIGEST";
    /** 通知点击跳转的管理端路由 */
    private static final String NOTIFY_LINK = "/system/digest";
    /** 邮件主题前缀 */
    private static final String MAIL_SUBJECT_PREFIX = "【NOFRAME】站长日报 · ";
    /** 热门文章条数 */
    private static final int TOP_ARTICLE_LIMIT = 5;
    /** 异常统计窗口（小时） */
    private static final int ERROR_WINDOW_HOURS = 24;

    private final SysDailyDigestMapper digestMapper;
    private final DailyDigestPendingMapper pendingMapper;
    private final BlogVisitLogMapper visitLogMapper;
    private final BlogArticleMapper articleMapper;
    private final BlogCommentMapper commentMapper;
    private final BlogWebmentionMapper webmentionMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SysOperationLogMapper operationLogMapper;
    private final DigestSettingsService settingsService;
    private final AdminNotificationService adminNotificationService;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;
    private final EmailSender emailSender;
    private final ObjectMapper objectMapper;

    /**
     * 分页查询历史日报（按日期倒序，不返回 HTML 正文）。
     */
    public PageResult<DailyDigestVO> page(long page, long pageSize) {
        Page<SysDailyDigest> result = digestMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<SysDailyDigest>()
                        .select(SysDailyDigest::getId, SysDailyDigest::getDigestDate,
                                SysDailyDigest::getVisitCount, SysDailyDigest::getUniqueVisitorCount,
                                SysDailyDigest::getTopArticles, SysDailyDigest::getPendingArticles,
                                SysDailyDigest::getPendingComments, SysDailyDigest::getPendingGuestbook,
                                SysDailyDigest::getPendingQuestions, SysDailyDigest::getPendingWebmentions,
                                SysDailyDigest::getErrorCount, SysDailyDigest::getSummary,
                                SysDailyDigest::getSentEmail, SysDailyDigest::getCreateTime,
                                SysDailyDigest::getUpdateTime)
                        .orderByDesc(SysDailyDigest::getDigestDate));
        List<DailyDigestVO> records = result.getRecords().stream()
                .map(this::toVO)
                .toList();
        return PageResult.of(records, result.getTotal(), page, pageSize);
    }

    /**
     * 日报详情（含 HTML 正文，供后台预览）。
     */
    public DailyDigestDetailVO detail(Long id) {
        SysDailyDigest digest = id == null ? null : digestMapper.selectById(id);
        if (digest == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "日报不存在");
        }
        return toDetailVO(digest);
    }

    /**
     * 生成指定日期的站长日报（默认今天）；同一天重复生成会覆盖已有记录。
     */
    public DailyDigestDetailVO generate(LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        LocalDateTime start = day.atStartOfDay();

        long visitCount = visitLogMapper.countVisits(start, start.plusDays(1));
        long uniqueVisitorCount = visitLogMapper.countDistinctVisitors(start, start.plusDays(1));
        List<DigestTopArticleVO> topArticles = loadTopArticles();

        SysDailyDigest record = new SysDailyDigest();
        record.setDigestDate(day);
        record.setVisitCount(visitCount);
        record.setUniqueVisitorCount(uniqueVisitorCount);
        record.setTopArticles(writeTopArticles(topArticles));
        record.setPendingArticles(countInt(articleMapper.selectCount(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getReviewStatus, 1))));
        record.setPendingComments(countInt(commentMapper.selectCount(new LambdaQueryWrapper<BlogComment>()
                .eq(BlogComment::getStatus, 0))));
        record.setPendingGuestbook(countInt(pendingMapper.countPendingGuestbook()));
        record.setPendingQuestions(countInt(pendingMapper.countPendingQuestions()));
        record.setPendingWebmentions(countInt(webmentionMapper.selectCount(new LambdaQueryWrapper<BlogWebmention>()
                .eq(BlogWebmention::getStatus, 0))));
        record.setErrorCount(countInt(loadErrorCount(LocalDateTime.now().minusHours(ERROR_WINDOW_HOURS))));

        DigestContentRenderer.Rendered rendered = DigestContentRenderer.render(record, topArticles);
        record.setContentHtml(rendered.html());
        record.setSummary(rendered.summary());
        record.setSentEmail(0);

        SysDailyDigest saved = save(record);
        log.info("站长日报已生成: date={}, id={}, visit={}, uniqueVisitor={}, error={}",
                day, saved.getId(), visitCount, uniqueVisitorCount, saved.getErrorCount());

        adminNotificationService.notifyAdmins(NOTIFY_TYPE, "站长日报 · " + day,
                rendered.summary(), NOTIFY_BIZ_TYPE, saved.getId(), NOTIFY_LINK);

        if (sendDigestMail(day, rendered)) {
            digestMapper.update(null, new LambdaUpdateWrapper<SysDailyDigest>()
                    .eq(SysDailyDigest::getId, saved.getId())
                    .set(SysDailyDigest::getSentEmail, 1));
            saved.setSentEmail(1);
        }
        return toDetailVO(saved);
    }

    /**
     * 每分钟检查一次：开关开启、当前时刻与配置时间一致且当日尚无日报时生成。
     */
    public void scheduledTick() {
        DigestSettings settings = settingsService.settings();
        if (!settings.enabled()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.getHour() != settings.hour() || now.getMinute() != settings.minute()) {
            return;
        }
        LocalDate day = now.toLocalDate();
        Long existing = digestMapper.selectCount(new LambdaQueryWrapper<SysDailyDigest>()
                .eq(SysDailyDigest::getDigestDate, day));
        if (existing != null && existing > 0) {
            return;
        }
        generate(day);
    }

    /**
     * 同一天已存在日报时覆盖更新，保证 digest_date 唯一。
     */
    private SysDailyDigest save(SysDailyDigest record) {
        SysDailyDigest existing = digestMapper.selectOne(new LambdaQueryWrapper<SysDailyDigest>()
                .eq(SysDailyDigest::getDigestDate, record.getDigestDate()));
        if (existing == null) {
            digestMapper.insert(record);
            return record;
        }
        record.setId(existing.getId());
        digestMapper.updateById(record);
        return record;
    }

    private List<DigestTopArticleVO> loadTopArticles() {
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .select(BlogArticle::getId, BlogArticle::getTitle, BlogArticle::getViewCount)
                .orderByDesc(BlogArticle::getViewCount)
                .last("LIMIT " + TOP_ARTICLE_LIMIT));
        return articles.stream().map(article -> {
            DigestTopArticleVO vo = new DigestTopArticleVO();
            vo.setId(article.getId());
            vo.setTitle(article.getTitle());
            vo.setViewCount(article.getViewCount() == null ? 0L : article.getViewCount());
            return vo;
        }).toList();
    }

    /**
     * 近 24 小时异常：失败登录数 + 操作描述含「失败」或「异常」的操作日志数。
     */
    private long loadErrorCount(LocalDateTime since) {
        long failedLogins = count(loginLogMapper.selectCount(new LambdaQueryWrapper<SysLoginLog>()
                .eq(SysLoginLog::getSuccess, 0)
                .ge(SysLoginLog::getCreateTime, since)));
        long failedOperations = count(operationLogMapper.selectCount(new LambdaQueryWrapper<SysOperationLog>()
                .ge(SysOperationLog::getCreateTime, since)
                .and(wrapper -> wrapper.like(SysOperationLog::getOperation, "失败")
                        .or().like(SysOperationLog::getOperation, "异常"))));
        return failedLogins + failedOperations;
    }

    /**
     * 向所有启用的管理员发送 HTML 日报邮件；邮件未启用 / 未配置时跳过，不影响日报生成。
     *
     * @return 是否至少有一封发送成功
     */
    private boolean sendDigestMail(LocalDate day, DigestContentRenderer.Rendered rendered) {
        List<Long> adminIds = userRoleMapper.selectActiveAdminUserIds();
        if (adminIds == null || adminIds.isEmpty()) {
            return false;
        }
        List<SysUser> admins = userMapper.selectBatchIds(adminIds);
        if (admins == null || admins.isEmpty()) {
            return false;
        }
        EmailContent content = new EmailContent(MAIL_SUBJECT_PREFIX + day,
                rendered.text(), rendered.html());
        boolean sent = false;
        for (SysUser admin : admins) {
            String email = admin.getEmail();
            if (!StringUtils.hasText(email)) {
                continue;
            }
            try {
                emailSender.sendHtml(email.trim(), content);
                sent = true;
            } catch (BusinessException e) {
                // 邮件未启用 / 未配置 / SMTP 不可用：属于全局配置问题，记一次日志后放弃剩余管理员
                log.warn("站长日报邮件未发送: date={}, reason={}", day, e.getMessage());
                return sent;
            } catch (RuntimeException e) {
                log.warn("站长日报邮件发送失败: date={}, adminId={}, error={}", day, admin.getId(), e.getMessage());
            }
        }
        return sent;
    }

    private String writeTopArticles(List<DigestTopArticleVO> topArticles) {
        try {
            return objectMapper.writeValueAsString(topArticles);
        } catch (Exception e) {
            log.warn("热门文章序列化失败: {}", e.getMessage());
            return "[]";
        }
    }

    private List<DigestTopArticleVO> parseTopArticles(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<DigestTopArticleVO>>() {
            });
        } catch (Exception e) {
            log.warn("热门文章解析失败: {}", e.getMessage());
            return List.of();
        }
    }

    private DailyDigestVO toVO(SysDailyDigest digest) {
        return fill(new DailyDigestVO(), digest);
    }

    private DailyDigestDetailVO toDetailVO(SysDailyDigest digest) {
        DailyDigestDetailVO vo = fill(new DailyDigestDetailVO(), digest);
        vo.setContentHtml(digest.getContentHtml());
        return vo;
    }

    private <T extends DailyDigestVO> T fill(T vo, SysDailyDigest digest) {
        vo.setId(digest.getId());
        vo.setDigestDate(digest.getDigestDate());
        vo.setVisitCount(count(digest.getVisitCount()));
        vo.setUniqueVisitorCount(count(digest.getUniqueVisitorCount()));
        vo.setTopArticles(parseTopArticles(digest.getTopArticles()));
        vo.setPendingArticles(countInt(digest.getPendingArticles()));
        vo.setPendingComments(countInt(digest.getPendingComments()));
        vo.setPendingGuestbook(countInt(digest.getPendingGuestbook()));
        vo.setPendingQuestions(countInt(digest.getPendingQuestions()));
        vo.setPendingWebmentions(countInt(digest.getPendingWebmentions()));
        vo.setErrorCount(countInt(digest.getErrorCount()));
        vo.setSummary(digest.getSummary());
        vo.setSentEmail(countInt(digest.getSentEmail()));
        vo.setCreateTime(digest.getCreateTime());
        vo.setUpdateTime(digest.getUpdateTime());
        return vo;
    }

    private long count(Number value) {
        return value == null ? 0L : value.longValue();
    }

    private int countInt(Number value) {
        return value == null ? 0 : value.intValue();
    }
}
