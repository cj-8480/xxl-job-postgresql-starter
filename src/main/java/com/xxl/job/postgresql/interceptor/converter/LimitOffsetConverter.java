package com.xxl.job.postgresql.interceptor.converter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convert MySQL LIMIT offset, count to PostgreSQL OFFSET offset LIMIT count
 */
public class LimitOffsetConverter implements SqlConverter {

    private static final Pattern LIMIT_OFFSET_PATTERN = Pattern.compile(
            "\\bLIMIT\\s+(\\S+)\\s*,\\s*(\\S+)\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    @Override
    public String convert(String sql) {
        Matcher m = LIMIT_OFFSET_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        StringBuffer sb = new StringBuffer();
        m.reset();
        while (m.find()) {
            String offset = m.group(1);
            String count = m.group(2);
            m.appendReplacement(sb, Matcher.quoteReplacement("OFFSET " + offset + " LIMIT " + count));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
