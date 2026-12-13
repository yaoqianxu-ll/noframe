package com.noframe.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.autoconfigure.ConfigurationCustomizer;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.noframe.config.NoframeProperties;
import com.noframe.observability.SqlMetricsInterceptor;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置：分页插件与 SQL 指标。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }

    @Bean
    public SqlMetricsInterceptor sqlMetricsInterceptor(MeterRegistry meterRegistry,
                                                       NoframeProperties properties) {
        return new SqlMetricsInterceptor(meterRegistry, properties);
    }

    /**
     * 通过 ConfigurationCustomizer 注册，确保与 MyBatis-Plus 内置插件同时生效。
     */
    @Bean
    public ConfigurationCustomizer sqlMetricsConfigurationCustomizer(SqlMetricsInterceptor interceptor) {
        return configuration -> configuration.addInterceptor(interceptor);
    }
}
