package com.xxl.job.postgresql.interceptor.converter;

import java.util.regex.Pattern;

/**
 * Convert IFNULL(x, y) to COALESCE(x, y)
 */
public class IfNullConverter implements SqlConverter {

    private static final Pattern IFNULL_PATTERN = Pattern.compile(
            "\\bIFNULL\\s*\\(", Pattern.CASE_INSENSITIVE);

    @Override
    public String convert(String sql) {
        return IFNULL_PATTERN.matcher(sql).replaceAll("COALESCE(");
    }
}
