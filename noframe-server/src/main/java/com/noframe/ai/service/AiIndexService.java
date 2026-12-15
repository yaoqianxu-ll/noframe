package com.noframe.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.noframe.ai.config.AiConfigService;
import com.noframe.ai.config.AiSettings;
import com.noframe.ai.model.AiChunkDocument;
import com.noframe.ai.util.MarkdownChunker;
import com.noframe.ai.vo.AiStatusVO;
import com.noframe.article.entity.BlogArticle;
import com.noframe.article.mapper.BlogArticleMapper;
import com.noframe.common.exception.BusinessException;
import com.noframe.note.entity.BlogNote;
import com.noframe.note.mapper.BlogNoteMapper;
import com.noframe.project.entity.BlogProject;
import com.noframe.project.mapper.BlogProjectMapper;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 语义索引构建：把已发布内容切片、向量化并写入 Elasticsearch。
 * 重建在独立线程池中执行，避免阻塞后台请求。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiIndexService {

    private static final int EMBED_BATCH_SIZE = 16;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AiConfigService configService;
    private final AiClient aiClient;
    private final AiEsClient esClient;
    private final BlogArticleMapper articleMapper;
    private final BlogNoteMapper noteMapper;
    private final BlogProjectMapper projectMapper;

    @Resource(name = "aiExecutor")
    private ThreadPoolTaskExecutor aiExecutor;

    private final AtomicBoolean indexing = new AtomicBoolean(false);
    private volatile String lastMessage = "语义索引尚未重建";
    private volatile LocalDateTime lastRunAt;

    public void rebuildAsync() {
        AiSettings settings = configService.settings();
        if (!settings.searchReady()) {
            throw new BusinessException("请先在系统配置中启用 AI，并填写 Base URL、Embedding 模型与维度");
        }
        if (!indexing.compareAndSet(false, true)) {
            throw new BusinessException("语义索引正在重建，请稍后再试");
        }
        lastMessage = "正在收集已发布内容…";
        lastRunAt = LocalDateTime.now();
        try {
            aiExecutor.execute(() -> {
                try {
                    doRebuild(settings);
                } catch (Exception e) {
                    lastMessage = "重建失败：" + e.getMessage();
                    log.warn("语义索引重建失败: {}", e.getMessage());
                } finally {
                    indexing.set(false);
                }
            });
        } catch (RuntimeException e) {
            indexing.set(false);
            lastMessage = "重建启动失败";
            throw new BusinessException("语义索引重建启动失败");
        }
    }

    public AiStatusVO status(boolean includeDetail) {
        AiSettings settings = configService.settings();
        AiStatusVO vo = new AiStatusVO();
        vo.setEnabled(settings.enabled());
        vo.setSearchEnabled(settings.searchReady());
        vo.setChatEnabled(settings.chatReady());
        vo.setIndexing(indexing.get());
        long count = 0;
        if (settings.searchReady()) {
            try {
                count = esClient.count(AiEsClient.INDEX_NAME);
            } catch (BusinessException e) {
                log.debug("读取语义索引数量失败: {}", e.getMessage());
            }
        }
        vo.setChunkCount(count);
        vo.setChatModel(settings.chatModel());
        if (includeDetail) {
            vo.setLastMessage(lastMessage);
            vo.setLastRunAt(lastRunAt == null ? null : lastRunAt.format(DATE_FORMAT));
        }
        return vo;
    }

    /**
     * 内容发布 / 修改后增量更新语义索引；索引尚不存在时等待管理员重建。
     */
    public void syncAfterCommit(String contentType, Long id) {
        AiSettings settings = configService.settings();
        if (!settings.searchReady() || id == null) {
            return;
        }
        try {
            aiExecutor.execute(() -> syncOne(settings, contentType, id));
        } catch (RuntimeException e) {
            log.warn("提交语义索引增量更新失败: {}", e.getMessage());
        }
    }

    public void removeAfterCommit(String contentType, Long id) {
        AiSettings settings = configService.settings();
        if (!settings.searchReady() || id == null) {
            return;
        }
        try {
            aiExecutor.execute(() -> {
                try {
                    if (esClient.indexExists(AiEsClient.INDEX_NAME)) {
                        esClient.deleteByBiz(AiEsClient.INDEX_NAME, contentType, id);
                        esClient.refresh(AiEsClient.INDEX_NAME);
                    }
                } catch (Exception e) {
                    log.warn("移除语义索引片段失败: {}", e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            log.warn("提交语义索引移除任务失败: {}", e.getMessage());
        }
    }

    private void doRebuild(AiSettings settings) {
        List<AiChunkDocument> chunks = collectChunks();
        esClient.recreateIndex(AiEsClient.INDEX_NAME, settings.embeddingDim());
        if (chunks.isEmpty()) {
            lastMessage = "没有可索引的已发布内容";
            return;
        }
        int total = chunks.size();
        int done = 0;
        for (int start = 0; start < total; start += EMBED_BATCH_SIZE) {
            List<AiChunkDocument> batch = chunks.subList(start, Math.min(start + EMBED_BATCH_SIZE, total));
            embedAndIndex(settings, batch);
            done += batch.size();
            lastMessage = "已索引 " + done + "/" + total + " 个片段";
        }
        esClient.refresh(AiEsClient.INDEX_NAME);
        lastMessage = "重建完成，共 " + total + " 个片段";
        log.info("语义索引重建完成，共 {} 个片段", total);
    }

    private void syncOne(AiSettings settings, String contentType, Long id) {
        try {
            if (!esClient.indexExists(AiEsClient.INDEX_NAME)) {
                lastMessage = "语义索引不存在，请先在后台重建索引";
                return;
            }
            esClient.deleteByBiz(AiEsClient.INDEX_NAME, contentType, id);
            List<AiChunkDocument> chunks = collectOne(contentType, id);
            if (chunks.isEmpty()) {
                esClient.refresh(AiEsClient.INDEX_NAME);
                lastMessage = "已移除内容 " + contentType + " #" + id + " 的语义片段";
                return;
            }
            embedAndIndex(settings, chunks);
            esClient.refresh(AiEsClient.INDEX_NAME);
            lastMessage = "已增量更新 " + contentType + " #" + id + "，共 " + chunks.size() + " 个片段";
        } catch (Exception e) {
            lastMessage = "增量索引失败：" + e.getMessage();
            log.warn("语义索引增量更新失败，type={}，id={}：{}", contentType, id, e.getMessage());
        }
    }

    private void embedAndIndex(AiSettings settings, List<AiChunkDocument> batch) {
        List<String> texts = batch.stream().map(this::embeddingText).toList();
        List<float[]> vectors = aiClient.embed(texts, settings);
        List<AiChunkDocument> indexed = new ArrayList<>(batch.size());
        for (int i = 0; i < batch.size(); i++) {
            AiChunkDocument chunk = batch.get(i);
            indexed.add(new AiChunkDocument(chunk.chunkId(), chunk.contentType(), chunk.bizId(),
                    chunk.title(), chunk.slug(), chunk.heading(), chunk.content(), chunk.url(),
                    chunk.publishTime(), chunk.viewCount(), toList(vectors.get(i))));
        }
        esClient.bulkIndex(AiEsClient.INDEX_NAME, indexed);
    }

    private List<AiChunkDocument> collectOne(String contentType, Long id) {
        List<AiChunkDocument> chunks = new ArrayList<>();
        switch (contentType) {
            case "ARTICLE" -> {
                BlogArticle article = articleMapper.selectById(id);
                if (article != null && Integer.valueOf(1).equals(article.getStatus())
                        && Integer.valueOf(2).equals(article.getReviewStatus())) {
                    addChunks(chunks, "ARTICLE", article.getId(), article.getTitle(), article.getSlug(),
                            article.getContent(), "/journal/" + article.getSlug(),
                            article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime(),
                            article.getViewCount());
                }
            }
            case "NOTE" -> {
                BlogNote note = noteMapper.selectById(id);
                if (note != null && Integer.valueOf(1).equals(note.getStatus())) {
                    addChunks(chunks, "NOTE", note.getId(), note.getTitle(), note.getSlug(),
                            note.getContent(), "/notes/" + note.getSlug(),
                            note.getPublishTime() != null ? note.getPublishTime() : note.getCreateTime(),
                            note.getViewCount());
                }
            }
            case "PROJECT" -> {
                BlogProject project = projectMapper.selectById(id);
                if (project != null && Integer.valueOf(1).equals(project.getStatus())) {
                    addChunks(chunks, "PROJECT", project.getId(), project.getTitle(), project.getSlug(),
                            project.getContent(), "/works/" + project.getSlug(),
                            project.getCreateTime(), project.getViewCount());
                }
            }
            default -> {
            }
        }
        return chunks;
    }

    private List<AiChunkDocument> collectChunks() {
        List<AiChunkDocument> chunks = new ArrayList<>();

        List<BlogArticle> articles = articleMapper.selectList(new LambdaQueryWrapper<BlogArticle>()
                .eq(BlogArticle::getStatus, 1)
                .eq(BlogArticle::getReviewStatus, 2));
        for (BlogArticle article : articles) {
            addChunks(chunks, "ARTICLE", article.getId(), article.getTitle(), article.getSlug(),
                    article.getContent(), "/journal/" + article.getSlug(),
                    article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime(),
                    article.getViewCount());
        }

        List<BlogNote> notes = noteMapper.selectList(new LambdaQueryWrapper<BlogNote>()
                .eq(BlogNote::getStatus, 1));
        for (BlogNote note : notes) {
            addChunks(chunks, "NOTE", note.getId(), note.getTitle(), note.getSlug(),
                    note.getContent(), "/notes/" + note.getSlug(),
                    note.getPublishTime() != null ? note.getPublishTime() : note.getCreateTime(),
                    note.getViewCount());
        }

        List<BlogProject> projects = projectMapper.selectList(new LambdaQueryWrapper<BlogProject>()
                .eq(BlogProject::getStatus, 1));
        for (BlogProject project : projects) {
            addChunks(chunks, "PROJECT", project.getId(), project.getTitle(), project.getSlug(),
                    project.getContent(), "/works/" + project.getSlug(),
                    project.getCreateTime(), project.getViewCount());
        }
        return chunks;
    }

    private void addChunks(List<AiChunkDocument> chunks, String type, Long id, String title,
                           String slug, String content, String url, LocalDateTime publishTime,
                           Long viewCount) {
        List<MarkdownChunker.Chunk> parts = MarkdownChunker.chunk(content);
        for (int i = 0; i < parts.size(); i++) {
            MarkdownChunker.Chunk part = parts.get(i);
            chunks.add(new AiChunkDocument(
                    type.toLowerCase() + "_" + id + "_" + i,
                    type,
                    id,
                    title == null ? "" : title,
                    slug == null ? "" : slug,
                    part.heading(),
                    part.content(),
                    url,
                    publishTime == null ? "" : publishTime.format(DATE_FORMAT),
                    viewCount == null ? 0L : viewCount,
                    null));
        }
    }

    private String embeddingText(AiChunkDocument chunk) {
        StringBuilder text = new StringBuilder();
        if (!chunk.title().isEmpty()) {
            text.append(chunk.title()).append('\n');
        }
        if (!chunk.heading().isEmpty()) {
            text.append(chunk.heading()).append('\n');
        }
        text.append(chunk.content());
        return text.toString();
    }

    private List<Float> toList(float[] vector) {
        List<Float> values = new ArrayList<>(vector.length);
        for (float value : vector) {
            values.add(value);
        }
        return values;
    }
}
