package com.xxl.job.postgresql.interceptor.converter;

import java.util.regex.Pattern;

/**
 * Convert MySQL backtick quoting to PostgreSQL double-quote quoting: `identifier` -> "identifier"
 */
public class BacktickConverter implements SqlConverter {

    private static final Pattern BACKTICK_PATTERN = Pattern.compile("`([^`]+)`");

    @Override
    public String convert(String sql) {
        return BACKTICK_PATTERN.matcher(sql).replaceAll("\"$1\"");
    }
}
