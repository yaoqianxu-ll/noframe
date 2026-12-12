package com.noframe.search.mapper;

import com.noframe.search.entity.SearchDocument;
import org.dromara.easyes.core.kernel.BaseEsMapper;

/**
 * 全站检索索引 Mapper。
 *
 * <p>注意：Easy-Es 的 Mapper 必须与 MyBatis-Plus 的 Mapper 放在不同包下，
 * 且不能标注 {@code @Mapper}，否则两套扫描器会互相干扰。</p>
 */
public interface SearchDocumentMapper extends BaseEsMapper<SearchDocument> {
}
