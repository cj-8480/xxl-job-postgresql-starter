package com.xxl.job.postgresql.interceptor;

import com.xxl.job.postgresql.interceptor.converter.SqlConverter;
import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.*;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.List;

/**
 * MyBatis interceptor: MySQL SQL to PostgreSQL SQL automatic compatibility conversion.
 * <p>
 * Targeted per-mapper-method dispatch for efficiency - only methods that
 * actually contain MySQL-specific syntax are processed, and only the
 * specific conversion rules they need are applied.
 * <p>
 * Conversion rules:
 * <ul>
 *   <li>IFNULL(x, y) to COALESCE(x, y)</li>
 *   <li>DATE_FORMAT(expr, '%Y-%m-%d') to TO_CHAR(expr, 'YYYY-MM-DD')</li>
 *   <li>DATE_ADD(expr, INTERVAL n UNIT) to (expr + (n) * INTERVAL '1 UNIT')</li>
 *   <li>`identifier` to identifier (remove backticks)</li>
 *   <li>!(expr) to NOT (expr)</li>
 *   <li>LIMIT offset, count to OFFSET offset LIMIT count</li>
 *   <li>ON DUPLICATE KEY UPDATE to ON CONFLICT (...) DO UPDATE SET</li>
 * </ul>
 *
 * @see ConversionRuleRegistry
 * @see SqlConverter
 */
@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class MySqlCompatibilityInterceptor implements Interceptor {

    public MySqlCompatibilityInterceptor() {
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        StatementHandler handler = (StatementHandler) invocation.getTarget();

        // Resolve the MappedStatement to identify the mapper method
        MetaObject metaObject = SystemMetaObject.forObject(handler);
        MappedStatement ms = (MappedStatement) metaObject.getValue("delegate.mappedStatement");
        String shortId = extractShortId(ms.getId());

        // Fast path: skip methods that need no conversion
        List<SqlConverter> converters = ConversionRuleRegistry.getConverters(shortId);
        if (converters == null) {
            return invocation.proceed();
        }

        BoundSql boundSql = handler.getBoundSql();
        String originalSql = boundSql.getSql();
        String newSql = originalSql;

        // Apply only the required conversions in order
        for (SqlConverter converter : converters) {
            newSql = converter.convert(newSql);
        }

        if (!originalSql.equals(newSql)) {
            Field sqlField = BoundSql.class.getDeclaredField("sql");
            sqlField.setAccessible(true);
            sqlField.set(boundSql, newSql);
        }

        return invocation.proceed();
    }

    /**
     * Extract short mapper method id from full MappedStatement id.
     * e.g. "com.xxl.job.admin.mapper.XxlJobLogMapper.findLogReport" -> "XxlJobLogMapper.findLogReport"
     */
    private static String extractShortId(String fullId) {
        int lastDot = fullId.lastIndexOf('.');
        if (lastDot <= 0) return fullId;
        int secondLastDot = fullId.lastIndexOf('.', lastDot - 1);
        return secondLastDot < 0 ? fullId : fullId.substring(secondLastDot + 1);
    }
}
