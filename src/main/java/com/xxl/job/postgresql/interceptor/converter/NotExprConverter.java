package com.xxl.job.postgresql.interceptor.converter;

import java.util.regex.Pattern;

/**
 * Convert MySQL !(expr) to PostgreSQL NOT (expr)
 */
public class NotExprConverter implements SqlConverter {

    private static final Pattern NOT_PATTERN = Pattern.compile("!\\s*\\(");

    @Override
    public String convert(String sql) {
        return NOT_PATTERN.matcher(sql).replaceAll("NOT (");
    }
}
