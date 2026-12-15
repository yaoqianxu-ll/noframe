package com.noframe.newsletter.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.auth.service.EmailSender;
import com.noframe.auth.util.EmailTemplateRenderer;
import com.noframe.auth.util.EmailTemplateRenderer.DigestArticle;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.common.exception.BusinessException;
import com.noframe.common.result.PageResult;
import com.noframe.common.result.ResultCode;
import com.noframe.newsletter.dto.NewsletterSubscribeRequest;
import com.noframe.newsletter.dto.NewsletterUnsubscribeRequest;
import com.noframe.newsletter.entity.NewsletterSendLog;
import com.noframe.newsletter.entity.NewsletterSubscriber;
import com.noframe.newsletter.mapper.NewsletterSendLogMapper;
import com.noframe.newsletter.mapper.NewsletterSubscriberMapper;
import com.noframe.newsletter.mq.NewsletterArticle;
import com.noframe.newsletter.mq.NewsletterSendEvent;
import com.noframe.newsletter.mq.NewsletterSendEventPublisher;
import com.noframe.newsletter.service.NewsletterConfigService.NewsletterSettings;
import com.noframe.newsletter.vo.NewsletterSendLogVO;
import com.noframe.newsletter.vo.NewsletterStatusVO;
import com.noframe.newsletter.vo.NewsletterSubscriberVO;
import com.noframe.site.service.SiteUrlProvider;
import com.noframe.user.entity.SysUser;
import com.noframe.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Newsletter 周报订阅与投递服务。
 */
@Service
@RequiredArgsConstructor
public class NewsletterService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final NewsletterSubscriberMapper subscriberMapper;
    private final NewsletterSendLogMapper sendLogMapper;
    private final BlogArticleMapper articleMapper;
    private final SysUserMapper userMapper;
    private final NewsletterConfigService configService;
    private final NewsletterSendEventPublisher publisher;
    private final EmailSender emailSender;
    private final SiteUrlProvider siteUrlProvider;

    public NewsletterStatusVO status(Long userId) {
        NewsletterSettings settings = configService.settings();
        NewsletterStatusVO vo = new NewsletterStatusVO();
        vo.setEnabled(settings.enabled());
        if (userId == null) {
            return vo;
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            return vo;
        }
        NewsletterSubscriber subscriber = subscriberMapper.selectOne(
                new LambdaQueryWrapper<NewsletterSubscriber>()
                        .eq(NewsletterSubscriber::getUserId, userId)
                        .eq(NewsletterSubscriber::getStatus, 1)
                        .orderByDesc(NewsletterSubscriber::getId)
                        .last("LIMIT 1"));
        if (subscriber == null && StringUtils.hasText(user.getEmail())) {
            subscriber = subscriberMapper.selectOne(new LambdaQueryWrapper<NewsletterSubscriber>()
                    .eq(NewsletterSubscriber::getEmail, user.getEmail().trim().toLowerCase()));
        }
        if (subscriber != null) {
            vo.setSubscribed(subscriber.getStatus() != null && subscriber.getStatus() == 1);
            if (vo.isSubscribed()) {
                vo.setEmail(subscriber.getEmail());
            }
        }
        return vo;
    }

    @Transactional
    public NewsletterStatusVO subscribe(NewsletterSubscribeRequest request, Long userId) {
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        String input = request.getEmail() == null ? "" : request.getEmail().trim().toLowerCase();
        String email = StringUtils.hasText(input) ? input
                : (user == null || !StringUtils.hasText(user.getEmail())
                ? "" : user.getEmail().trim().toLowerCase());
        if (!StringUtils.hasText(email)) {
            throw new BusinessException("请输入订阅邮箱");
        }
        if (!email.matches(EMAIL_PATTERN) || email.length() > 128) {
            throw new BusinessException("邮箱格式不正确");
        }
        Long linkedUserId = user == null ? null : user.getId();
        NewsletterSubscriber existing = subscriberMapper.selectOne(
                new LambdaQueryWrapper<NewsletterSubscriber>().eq(NewsletterSubscriber::getEmail, email));
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            NewsletterSubscriber subscriber = new NewsletterSubscriber();
            subscriber.setUserId(linkedUserId);
            subscriber.setEmail(email);
            subscriber.setStatus(1);
            subscriber.setUnsubscribeToken(UUID.randomUUID().toString().replace("-", ""));
            subscriber.setSubscribeTime(now);
            subscriberMapper.insert(subscriber);
        } else {
            existing.setStatus(1);
            existing.setSubscribeTime(now);
            existing.setUnsubscribeTime(null);
            if (existing.getUserId() == null && linkedUserId != null) {
                existing.setUserId(linkedUserId);
            }
            subscriberMapper.updateById(existing);
        }
        NewsletterStatusVO vo = new NewsletterStatusVO();
        vo.setEnabled(configService.settings().enabled());
        vo.setSubscribed(true);
        vo.setEmail(email);
        return vo;
    }

    @Transactional
    public void unsubscribe(NewsletterUnsubscribeRequest request, Long userId) {
        NewsletterSubscriber subscriber = null;
        if (StringUtils.hasText(request.getToken())) {
            subscriber = subscriberMapper.selectOne(new LambdaQueryWrapper<NewsletterSubscriber>()
                    .eq(NewsletterSubscriber::getUnsubscribeToken, request.getToken().trim()));
            if (subscriber == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "退订链接无效或已失效");
            }
        } else if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user == null || !StringUtils.hasText(user.getEmail())) {
                throw new BusinessException("当前账号未绑定邮箱");
            }
            String accountEmail = user.getEmail().trim().toLowerCase();
            String targetEmail = StringUtils.hasText(request.getEmail())
                    ? request.getEmail().trim().toLowerCase() : accountEmail;
            subscriber = subscriberMapper.selectOne(new LambdaQueryWrapper<NewsletterSubscriber>()
                    .eq(NewsletterSubscriber::getEmail, targetEmail));
            if (subscriber == null) {
                return;
            }
            boolean ownLinked = subscriber.getUserId() != null && subscriber.getUserId().equals(userId);
            if (!ownLinked && !targetEmail.equals(accountEmail)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能退订当前账号绑定的邮箱");
            }
        }
        if (subscriber == null) {
            throw new BusinessException("请提供退订令牌或登录后操作");
        }
        if (subscriber.getStatus() != null && subscriber.getStatus() == 0) {
            return;
        }
        subscriber.setStatus(0);
        subscriber.setUnsubscribeTime(LocalDateTime.now());
        subscriberMapper.updateById(subscriber);
    }

    public PageResult<NewsletterSubscriberVO> pageSubscribers(long page, long pageSize,
                                                              String keyword, Integer status) {
        LambdaQueryWrapper<NewsletterSubscriber> wrapper = new LambdaQueryWrapper<NewsletterSubscriber>()
                .orderByDesc(NewsletterSubscriber::getCreateTime)
                .orderByDesc(NewsletterSubscriber::getId);
        if (status != null) {
            wrapper.eq(NewsletterSubscriber::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(NewsletterSubscriber::getEmail, keyword.trim());
        }
        Page<NewsletterSubscriber> result = subscriberMapper.selectPage(new Page<>(page, pageSize), wrapper);
        return PageResult.of(result.getRecords().stream().map(this::toSubscriberVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public void deleteSubscriber(Long id) {
        if (subscriberMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "订阅者不存在");
        }
        subscriberMapper.deleteById(id);
    }

    public PageResult<NewsletterSendLogVO> pageLogs(long page, long pageSize) {
        Page<NewsletterSendLog> result = sendLogMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<NewsletterSendLog>()
                        .orderByDesc(NewsletterSendLog::getCreateTime)
                        .orderByDesc(NewsletterSendLog::getId));
        return PageResult.of(result.getRecords().stream().map(this::toLogVO).toList(),
                result.getTotal(), page, pageSize);
    }

    public Map<String, Object> adminStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("subscriberCount", subscriberMapper.selectCount(
                new LambdaQueryWrapper<NewsletterSubscriber>().eq(NewsletterSubscriber::getStatus, 1)));
        stats.put("unsubscribedCount", subscriberMapper.selectCount(
                new LambdaQueryWrapper<NewsletterSubscriber>().eq(NewsletterSubscriber::getStatus, 0)));
        NewsletterSendLog latest = sendLogMapper.selectOne(new LambdaQueryWrapper<NewsletterSendLog>()
                .orderByDesc(NewsletterSendLog::getCreateTime)
                .orderByDesc(NewsletterSendLog::getId)
                .last("LIMIT 1"));
        stats.put("lastLog", latest == null ? null : toLogVO(latest));
        stats.put("settings", configService.settings());
        return stats;
    }

    /**
     * 生成并投递本期周报；SCHEDULED 触发会校验计划时间与重复发送。
     */
    public NewsletterSendLogVO sendWeekly(String triggerType) {
        NewsletterSettings settings = configService.settings();
        LocalDateTime now = LocalDateTime.now();
        if ("SCHEDULED".equals(triggerType)) {
            if (!settings.enabled()) {
                return null;
            }
            boolean recent = sendLogMapper.exists(new LambdaQueryWrapper<NewsletterSendLog>()
                    .eq(NewsletterSendLog::getTriggerType, "SCHEDULED")
                    .ge(NewsletterSendLog::getCreateTime, now.minusDays(6)));
            if (recent) {
                return null;
            }
        }
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .ge(BlogArticle::getPublishTime, now.minusDays(7))
                .orderByDesc(BlogArticle::getPublishTime)
                .last("LIMIT " + settings.maxArticles()));
        List<NewsletterArticle> articleItems = articles.stream()
                .map(article -> new NewsletterArticle(
                        article.getId(), article.getTitle(), article.getSummary(), article.getSlug(),
                        article.getPublishTime() == null ? "" : article.getPublishTime().format(TIME_FORMAT)))
                .toList();
        long recipients = subscriberMapper.selectCount(new LambdaQueryWrapper<NewsletterSubscriber>()
                .eq(NewsletterSubscriber::getStatus, 1));

        NewsletterSendLog logRecord = new NewsletterSendLog();
        logRecord.setTriggerType(triggerType);
        logRecord.setSubject(settings.subject());
        logRecord.setArticleCount(articles.size());
        logRecord.setRecipientCount((int) recipients);
        logRecord.setSuccessCount(0);
        logRecord.setFailCount(0);
        logRecord.setStatus("PENDING");
        logRecord.setMessage("");
        logRecord.setStartTime(now);
        sendLogMapper.insert(logRecord);

        if (articles.isEmpty()) {
            logRecord.setStatus("SKIPPED");
            logRecord.setMessage("最近 7 天没有新文章");
            logRecord.setFinishTime(LocalDateTime.now());
            sendLogMapper.updateById(logRecord);
            return toLogVO(logRecord);
        }
        if (recipients == 0) {
            logRecord.setStatus("SKIPPED");
            logRecord.setMessage("暂无订阅者");
            logRecord.setFinishTime(LocalDateTime.now());
            sendLogMapper.updateById(logRecord);
            return toLogVO(logRecord);
        }
        publisher.publish(new NewsletterSendEvent(logRecord.getId(), settings.subject(), articleItems));
        return toLogVO(logRecord);
    }

    /**
     * 定时任务入口：检查当前时间是否命中配置的发送计划。
     */
    public void scheduledTick() {
        NewsletterSettings settings = configService.settings();
        if (!settings.enabled()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.getDayOfWeek().getValue() != settings.weekday()) {
            return;
        }
        // 允许服务重启后在同一发送日内补发，sendWeekly 内部会按 6 天去重
        if (now.getHour() < settings.hour()
                || (now.getHour() == settings.hour() && now.getMinute() < settings.minute())) {
            return;
        }
        sendWeekly("SCHEDULED");
    }

    /**
     * 发送测试周报给指定邮箱（同步发送，便于管理端验证配置）。
     */
    public void sendTest(String email) {
        NewsletterSettings settings = configService.settings();
        LocalDateTime now = LocalDateTime.now();
        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2)
                .ge(BlogArticle::getPublishTime, now.minusDays(7))
                .orderByDesc(BlogArticle::getPublishTime)
                .last("LIMIT " + settings.maxArticles()));
        if (articles.isEmpty()) {
            articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                    .eq(BlogArticle::getStatus, 1)
                    .eq(BlogArticle::getReviewStatus, 2)
                    .orderByDesc(BlogArticle::getPublishTime)
                    .last("LIMIT " + settings.maxArticles()));
        }
        String siteUrl = siteUrlProvider.domain();
        List<DigestArticle> digest = articles.stream()
                .map(article -> new DigestArticle(
                        article.getTitle(), article.getSummary(),
                        siteUrl + "/journal/" + article.getSlug(),
                        article.getPublishTime() == null ? "" : article.getPublishTime().format(TIME_FORMAT)))
                .toList();
        EmailContent content = EmailTemplateRenderer.newsletter(
                "【测试】" + settings.subject(), siteUrl, digest, null);
        emailSender.sendHtml(email, content);
    }

    private NewsletterSubscriberVO toSubscriberVO(NewsletterSubscriber subscriber) {
        NewsletterSubscriberVO vo = new NewsletterSubscriberVO();
        vo.setId(subscriber.getId());
        vo.setUserId(subscriber.getUserId());
        vo.setEmail(subscriber.getEmail());
        vo.setStatus(subscriber.getStatus());
        vo.setSubscribeTime(subscriber.getSubscribeTime());
        vo.setUnsubscribeTime(subscriber.getUnsubscribeTime());
        vo.setCreateTime(subscriber.getCreateTime());
        return vo;
    }

    private NewsletterSendLogVO toLogVO(NewsletterSendLog logRecord) {
        NewsletterSendLogVO vo = new NewsletterSendLogVO();
        vo.setId(logRecord.getId());
        vo.setTriggerType(logRecord.getTriggerType());
        vo.setSubject(logRecord.getSubject());
        vo.setArticleCount(logRecord.getArticleCount());
        vo.setRecipientCount(logRecord.getRecipientCount());
        vo.setSuccessCount(logRecord.getSuccessCount());
        vo.setFailCount(logRecord.getFailCount());
        vo.setStatus(logRecord.getStatus());
        vo.setMessage(logRecord.getMessage());
        vo.setStartTime(logRecord.getStartTime());
        vo.setFinishTime(logRecord.getFinishTime());
        vo.setCreateTime(logRecord.getCreateTime());
        return vo;
    }
}
