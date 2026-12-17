package com.noframe.search.config;

import org.dromara.easyes.spring.annotation.EsMapperScan;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * Easy-Es Mapper 扫描配置。
 *
 * <p>仅在 {@code easy-es.enable=true} 时注册，关闭检索后应用仍可正常启动，
 * 搜索接口会自动回退到 MySQL 模糊检索。</p>
 */
@Configuration
@ConditionalOnProperty(name = "easy-es.enable", havingValue = "true", matchIfMissing = true)
@EsMapperScan("com.noframe.search.mapper")
public class SearchEsConfig {
}
