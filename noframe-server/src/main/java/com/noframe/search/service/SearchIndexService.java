package com.noframe.search.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.ai.service.AiIndexService;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import com.noframe.search.entity.SearchDocument;
import com.noframe.search.enums.SearchContentType;
import com.noframe.search.mapper.SearchDocumentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.easyes.core.conditions.select.LambdaEsQueryWrapper;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * 全站检索索引同步。
 *
 * <p>所有方法对业务保持“尽力而为”：检索服务不可用或写入失败时只记录日志，
 * 绝不阻断文章 / 笔记 / 作品的正常发布流程。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SearchIndexService {

    private static final int REBUILD_BATCH_SIZE = 500;

    private final ObjectProvider<SearchDocumentMapper> mapperProvider;
    private final ObjectProvider<AiIndexService> aiIndexServiceProvider;
    private final SearchDocumentAssembler assembler;
    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogProjectMapper projectMapper;

    @Value("${easy-es.address:localhost:9200}")
    private String esAddress;

    /**
     * 启动后先探测 Elasticsearch 连接并打印状态，再异步补齐索引。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null) {
            log.info("Easy-Es disabled, site search will use MySQL fallback");
            return;
        }
        try {
            mapper.existsIndex("noframe_search");
            log.info("Elasticsearch client connected successfully, address={}", esAddress);
        } catch (Exception e) {
            log.warn("Elasticsearch client connection failed, site search will use MySQL fallback: {}",
                    e.getMessage());
            return;
        }
        CompletableFuture.runAsync(this::syncIfEmpty);
    }

    public boolean enabled() {
        return mapperProvider.getIfAvailable() != null;
    }

    /**
     * 事务提交后再同步，避免数据库回滚而索引留下脏数据。
     */
    public void syncArticleAfterCommit(Long id) {
        afterCommit(() -> syncArticle(id));
    }

    public void syncNoteAfterCommit(Long id) {
        afterCommit(() -> syncNote(id));
    }

    public void syncProjectAfterCommit(Long id) {
        afterCommit(() -> syncProject(id));
    }

    public void removeAfterCommit(SearchContentType type, Long bizId) {
        afterCommit(() -> {
            remove(type, bizId);
            aiIndexServiceProvider.ifAvailable(ai -> ai.removeAfterCommit(type.name(), bizId));
        });
    }

    public void syncArticle(Long id) {
        if (!enabled()) {
            return;
        }
        try {
            BlogArticle article = articleMapper.selectById(id);
            if (article != null && isPublicArticle(article)) {
                save(assembler.fromArticle(article));
            } else {
                remove(SearchContentType.ARTICLE, id);
            }
        } catch (Exception e) {
            log.warn("同步文章索引失败，articleId={}：{}", id, e.getMessage());
        }
        aiIndexServiceProvider.ifAvailable(ai -> ai.syncAfterCommit("ARTICLE", id));
    }

    public void syncNote(Long id) {
        if (!enabled()) {
            return;
        }
        try {
            BlogNote note = noteMapper.selectById(id);
            if (note != null && Objects.equals(note.getStatus(), 1)) {
                save(assembler.fromNote(note));
            } else {
                remove(SearchContentType.NOTE, id);
            }
        } catch (Exception e) {
            log.warn("同步笔记索引失败，noteId={}：{}", id, e.getMessage());
        }
        aiIndexServiceProvider.ifAvailable(ai -> ai.syncAfterCommit("NOTE", id));
    }

    public void syncProject(Long id) {
        if (!enabled()) {
            return;
        }
        try {
            BlogProject project = projectMapper.selectById(id);
            if (project != null && Objects.equals(project.getStatus(), 1)) {
                save(assembler.fromProject(project));
            } else {
                remove(SearchContentType.PROJECT, id);
            }
        } catch (Exception e) {
            log.warn("同步作品索引失败，projectId={}：{}", id, e.getMessage());
        }
        aiIndexServiceProvider.ifAvailable(ai -> ai.syncAfterCommit("PROJECT", id));
    }

    public void remove(SearchContentType type, Long bizId) {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null || bizId == null) {
            return;
        }
        try {
            mapper.deleteById(type.documentId(bizId));
        } catch (Exception e) {
            log.warn("删除检索索引失败，type={}，bizId={}：{}", type, bizId, e.getMessage());
        }
    }

    /**
     * 全量重建索引。
     *
     * @return 重建的文档数；Easy-Es 未启用时返回 -1
     */
    public int rebuildAll() {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null) {
            return -1;
        }
        try {
            return doRebuild(mapper);
        } catch (Exception e) {
            log.error("全站检索索引重建失败", e);
            throw new BusinessException("检索索引重建失败：" + e.getMessage());
        }
    }

    private void syncIfEmpty() {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null) {
            return;
        }
        // Easy-Es 的索引托管在启动时异步执行，短暂重试避免在其完成前误判为空索引
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                Long count = mapper.selectCount(new LambdaEsQueryWrapper<SearchDocument>(SearchDocument.class));
                if (count != null && count > 0L) {
                    return;
                }
            } catch (Exception e) {
                log.debug("第 {} 次检查检索索引失败：{}", attempt + 1, e.getMessage());
            }
            try {
                Thread.sleep(1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        try {
            doRebuild(mapper);
        } catch (Exception e) {
            log.warn("启动时初始化检索索引失败，搜索将回退到数据库：{}", e.getMessage());
        }
    }

    private int doRebuild(SearchDocumentMapper mapper) {
        try {
            mapper.delete(new LambdaEsQueryWrapper<SearchDocument>(SearchDocument.class).matchAllQuery());
        } catch (Exception e) {
            // 索引可能尚未创建，忽略后再由写入自动建索引
            log.debug("清空检索索引时跳过：{}", e.getMessage());
        }
        List<SearchDocument> documents = collectPublishedDocuments();
        for (int i = 0; i < documents.size(); i += REBUILD_BATCH_SIZE) {
            mapper.insertBatch(documents.subList(i, Math.min(i + REBUILD_BATCH_SIZE, documents.size())));
        }
        log.info("全站检索索引重建完成，共 {} 条", documents.size());
        return documents.size();
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }

    private void save(SearchDocument document) {
        SearchDocumentMapper mapper = mapperProvider.getIfAvailable();
        if (mapper == null) {
            return;
        }
        mapper.insert(document);
    }

    private List<SearchDocument> collectPublishedDocuments() {
        List<SearchDocument> documents = new ArrayList<>();
        articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                        .eq(BlogArticle::getStatus, 1)
                        .eq(BlogArticle::getReviewStatus, 2))
                .forEach(article -> documents.add(assembler.fromArticle(article)));
        noteMapper.selectList(new LambdaQueryWrapper<BlogNote>().eq(BlogNote::getStatus, 1))
                .forEach(note -> documents.add(assembler.fromNote(note)));
        projectMapper.selectList(new LambdaQueryWrapper<BlogProject>().eq(BlogProject::getStatus, 1))
                .forEach(project -> documents.add(assembler.fromProject(project)));
        return documents;
    }

    private boolean isPublicArticle(BlogArticle article) {
        return Objects.equals(article.getStatus(), 1) && Objects.equals(article.getReviewStatus(), 2);
    }
}
