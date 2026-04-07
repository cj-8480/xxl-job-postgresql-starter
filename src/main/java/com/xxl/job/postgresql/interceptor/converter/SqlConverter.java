package com.xxl.job.postgresql.interceptor.converter;

/**
 * SQL conversion strategy interface for MySQL-to-PostgreSQL compatibility.
 */
public interface SqlConverter {

    /**
     * Convert MySQL-specific SQL syntax to PostgreSQL-compatible syntax.
     *
     * @param sql the original SQL string
     * @return the converted SQL string
     */
    String convert(String sql);
}
