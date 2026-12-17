package com.noframe.search.entity;

import com.noframe.search.constant.SearchHighlight;
import lombok.Data;
import org.dromara.easyes.annotation.HighLight;
import org.dromara.easyes.annotation.IndexField;
import org.dromara.easyes.annotation.IndexId;
import org.dromara.easyes.annotation.IndexName;
import org.dromara.easyes.annotation.Settings;
import org.dromara.easyes.annotation.rely.Analyzer;
import org.dromara.easyes.annotation.rely.FieldType;
import org.dromara.easyes.annotation.rely.IdType;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 全站检索统一文档：文章 / 笔记 / 作品共用同一个索引。
 *
 * <p>索引由 Easy-Es 自动托管。标题、摘要、正文使用标准分词器，
 * 无需额外安装 IK 插件；如需更精确的中文分词，可安装 IK 后把
 * {@link Analyzer#STANDARD} 调整为 {@link Analyzer#IK_SMART} 并重建索引。</p>
 */
@Data
@Settings(shardsNum = 1, replicasNum = 0)
@IndexName("noframe_search")
public class SearchDocument {

    /** 文档主键：类型小写 + 业务主键，例如 article_12。 */
    @IndexId(type = IdType.CUSTOMIZE)
    private String id;

    /** 内容类型：ARTICLE / NOTE / PROJECT。 */
    @IndexField(fieldType = FieldType.KEYWORD)
    private String type;

    /** 业务表主键，便于前端跳转与调试。 */
    @IndexField(fieldType = FieldType.LONG)
    private Long bizId;

    @HighLight(mappingField = "highlightTitle", fragmentSize = 80, numberOfFragments = 1,
            preTag = SearchHighlight.PRE_TAG, postTag = SearchHighlight.POST_TAG)
    @IndexField(fieldType = FieldType.TEXT, analyzer = Analyzer.STANDARD, searchAnalyzer = Analyzer.STANDARD)
    private String title;

    @HighLight(mappingField = "highlightSummary", fragmentSize = 140, numberOfFragments = 1,
            preTag = SearchHighlight.PRE_TAG, postTag = SearchHighlight.POST_TAG)
    @IndexField(fieldType = FieldType.TEXT, analyzer = Analyzer.STANDARD, searchAnalyzer = Analyzer.STANDARD)
    private String summary;

    @HighLight(mappingField = "highlightContent", fragmentSize = 160, numberOfFragments = 1,
            preTag = SearchHighlight.PRE_TAG, postTag = SearchHighlight.POST_TAG)
    @IndexField(fieldType = FieldType.TEXT, analyzer = Analyzer.STANDARD, searchAnalyzer = Analyzer.STANDARD)
    private String content;

    @IndexField(fieldType = FieldType.KEYWORD)
    private String slug;

    @IndexField(fieldType = FieldType.KEYWORD, index = false)
    private String cover;

    @IndexField(fieldType = FieldType.KEYWORD)
    private String categoryName;

    @IndexField(fieldType = FieldType.KEYWORD)
    private List<String> tags;

    @IndexField(fieldType = FieldType.KEYWORD, index = false)
    private String authorName;

    @IndexField(fieldType = FieldType.DATE, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    @IndexField(fieldType = FieldType.LONG)
    private Long viewCount;

    @IndexField(exist = false)
    private String highlightTitle;

    @IndexField(exist = false)
    private String highlightSummary;

    @IndexField(exist = false)
    private String highlightContent;
}
