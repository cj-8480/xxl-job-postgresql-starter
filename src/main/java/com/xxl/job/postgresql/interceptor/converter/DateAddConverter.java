package com.xxl.job.postgresql.interceptor.converter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convert DATE_ADD(expr, INTERVAL n UNIT) to (CAST(expr AS timestamp) + (n) * INTERVAL '1 UNIT')
 */
public class DateAddConverter implements SqlConverter {

    private static final Pattern DATE_ADD_PATTERN = Pattern.compile(
            "\\bDATE_ADD\\s*\\(\\s*(.+?)\\s*,\\s*INTERVAL\\s+(.+?)\\s+(SECOND|MINUTE|HOUR|DAY|MONTH|YEAR)\\s*\\)",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String convert(String sql) {
        Matcher m = DATE_ADD_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        StringBuffer sb = new StringBuffer();
        m.reset();
        while (m.find()) {
            String expr = m.group(1);
            String interval = m.group(2);
            String unit = m.group(3).toUpperCase();
            String replacement = "(CAST(" + expr + " AS timestamp) + (" + interval + ") * INTERVAL '1 " + unit + "')";
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
