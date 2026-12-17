package com.noframe.newsletter.mq;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.auth.service.EmailSender;
import com.noframe.auth.util.EmailTemplateRenderer;
import com.noframe.auth.util.EmailTemplateRenderer.DigestArticle;
import com.noframe.auth.util.EmailTemplateRenderer.EmailContent;
import com.noframe.newsletter.entity.NewsletterSendLog;
import com.noframe.newsletter.entity.NewsletterSubscriber;
import com.noframe.newsletter.mapper.NewsletterSendLogMapper;
import com.noframe.newsletter.mapper.NewsletterSubscriberMapper;
import com.noframe.site.service.SiteUrlProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 将 Newsletter 周报逐封发送给订阅者，并回写发送记录。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NewsletterSendDispatcher {

    private final NewsletterSendLogMapper sendLogMapper;
    private final NewsletterSubscriberMapper subscriberMapper;
    private final EmailSender emailSender;
    private final SiteUrlProvider siteUrlProvider;

    public void dispatch(NewsletterSendEvent event) {
        if (event == null || event.getLogId() == null) {
            return;
        }
        NewsletterSendLog logRecord = sendLogMapper.selectById(event.getLogId());
        if (logRecord == null) {
            return;
        }
        logRecord.setStatus("RUNNING");
        if (logRecord.getStartTime() == null) {
            logRecord.setStartTime(LocalDateTime.now());
        }
        sendLogMapper.updateById(logRecord);

        List<NewsletterSubscriber> subscribers = subscriberMapper.selectList(
                new LambdaQueryWrapper<NewsletterSubscriber>()
                        .eq(NewsletterSubscriber::getStatus, 1));
        int success = 0;
        int fail = 0;
        String lastError = "";
        if (subscribers.isEmpty()) {
            logRecord.setStatus("SKIPPED");
            logRecord.setMessage("暂无订阅者");
            logRecord.setFinishTime(LocalDateTime.now());
            logRecord.setSuccessCount(0);
            logRecord.setFailCount(0);
            sendLogMapper.updateById(logRecord);
            return;
        }
        String siteUrl = siteUrlProvider.domain();
        List<DigestArticle> articles = event.getArticles() == null ? List.of()
                : event.getArticles().stream()
                .map(article -> new DigestArticle(
                        article.getTitle(),
                        article.getSummary(),
                        siteUrl + "/journal/" + article.getSlug(),
                        article.getPublishTime()))
                .toList();
        for (NewsletterSubscriber subscriber : subscribers) {
            try {
                String unsubscribeUrl = siteUrl + "/newsletter/unsubscribe?token=" + subscriber.getUnsubscribeToken();
                EmailContent content = EmailTemplateRenderer.newsletter(
                        event.getSubject(), siteUrl, articles, unsubscribeUrl);
                emailSender.sendHtml(subscriber.getEmail(), content);
                success++;
            } catch (RuntimeException e) {
                fail++;
                lastError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                log.warn("Newsletter 发送失败: subscriberId={}, error={}", subscriber.getId(), lastError);
            }
        }
        logRecord.setSuccessCount(success);
        logRecord.setFailCount(fail);
        logRecord.setFinishTime(LocalDateTime.now());
        if (fail == 0) {
            logRecord.setStatus("SUCCESS");
            logRecord.setMessage("已发送 " + success + " 封");
        } else if (success > 0) {
            logRecord.setStatus("PARTIAL");
            logRecord.setMessage("成功 " + success + " 封，失败 " + fail + " 封：" + lastError);
        } else {
            logRecord.setStatus("FAILED");
            logRecord.setMessage("全部发送失败：" + lastError);
        }
        if (logRecord.getMessage() != null && logRecord.getMessage().length() > 500) {
            logRecord.setMessage(logRecord.getMessage().substring(0, 500));
        }
        sendLogMapper.updateById(logRecord);
        log.info("Newsletter 发送完成: logId={}, success={}, fail={}",
                logRecord.getId(), success, fail);
    }
}
