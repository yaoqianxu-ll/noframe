package com.noframe.observability;

import com.noframe.config.NoframeProperties;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Plugin;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 统计 Mapper 语句耗时并记录慢 SQL。
 *
 * <p>只记录 Mapper 语句 ID，不记录 SQL 参数，避免邮箱、密码哈希等敏感数据进入日志。</p>
 */
@Slf4j
@Component
@Intercepts({
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class}),
        @Signature(type = Executor.class, method = "update",
                args = {MappedStatement.class, Object.class})
})
public class SqlMetricsInterceptor implements Interceptor {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final MeterRegistry meterRegistry;
    private final long slowThresholdNanos;
    private final Map<String, Timer> timers = new ConcurrentHashMap<>();

    public SqlMetricsInterceptor(MeterRegistry meterRegistry, NoframeProperties properties) {
        this.meterRegistry = meterRegistry;
        this.slowThresholdNanos = Math.max(properties.getSql().getSlowThresholdMs(), 1) * NANOS_PER_MILLI;
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        long start = System.nanoTime();
        try {
            return invocation.proceed();
        } finally {
            Object[] args = invocation.getArgs();
            if (args.length > 0 && args[0] instanceof MappedStatement statement) {
                record(statement.getId(), System.nanoTime() - start);
            }
        }
    }

    private void record(String statementId, long elapsedNanos) {
        Timer timer = timers.computeIfAbsent(statementId, id -> Timer.builder("noframe.sql")
                .tag("statement", id)
                .description("Mapper 语句耗时")
                .publishPercentileHistogram()
                .register(meterRegistry));
        timer.record(elapsedNanos, TimeUnit.NANOSECONDS);
        if (elapsedNanos >= slowThresholdNanos) {
            log.warn("慢 SQL: {} 耗时 {} ms", statementId, elapsedNanos / NANOS_PER_MILLI);
        }
    }

    @Override
    public Object plugin(Object target) {
        return Plugin.wrap(target, this);
    }

    @Override
    public void setProperties(Properties properties) {
        // 无额外配置
    }
}
