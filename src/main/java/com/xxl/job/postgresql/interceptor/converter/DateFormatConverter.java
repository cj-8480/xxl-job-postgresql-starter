package com.xxl.job.postgresql.interceptor.converter;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convert DATE_FORMAT(expr, '%Y-%m-%d') to TO_CHAR(expr, 'YYYY-MM-DD')
 */
public class DateFormatConverter implements SqlConverter {

    private static final Pattern DATE_FORMAT_PATTERN = Pattern.compile(
            "\\bDATE_FORMAT\\s*\\(", Pattern.CASE_INSENSITIVE);

    private static final Pattern MYSQL_DATE_TOKEN_PATTERN = Pattern.compile("%[YymdHis]");

    private static final Map<String, String> DATE_FORMAT_TOKENS = new HashMap<>();

    static {
        DATE_FORMAT_TOKENS.put("%Y", "YYYY");
        DATE_FORMAT_TOKENS.put("%y", "YY");
        DATE_FORMAT_TOKENS.put("%m", "MM");
        DATE_FORMAT_TOKENS.put("%d", "DD");
        DATE_FORMAT_TOKENS.put("%H", "HH24");
        DATE_FORMAT_TOKENS.put("%i", "MI");
        DATE_FORMAT_TOKENS.put("%s", "SS");
    }

    @Override
    public String convert(String sql) {
        Matcher m = DATE_FORMAT_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        StringBuffer sb = new StringBuffer();
        m.reset();
        while (m.find()) {
            m.appendReplacement(sb, "TO_CHAR(");
        }
        m.appendTail(sb);
        String result = sb.toString();

        Matcher tokenMatcher = MYSQL_DATE_TOKEN_PATTERN.matcher(result);
        if (tokenMatcher.find()) {
            StringBuffer sb2 = new StringBuffer();
            tokenMatcher.reset();
            while (tokenMatcher.find()) {
                String replacement = DATE_FORMAT_TOKENS.getOrDefault(tokenMatcher.group(), tokenMatcher.group());
                tokenMatcher.appendReplacement(sb2, replacement);
            }
            tokenMatcher.appendTail(sb2);
            result = sb2.toString();
        }
        return result;
    }
}
