package com.xxl.job.postgresql.interceptor;

import org.apache.ibatis.executor.statement.StatementHandler;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.plugin.*;

import java.lang.reflect.Field;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MyBatis interceptor: MySQL SQL to PostgreSQL SQL automatic compatibility conversion.
 * <p>
 * Conversion rules:
 * <ul>
 *   <li>IFNULL(x, y) to COALESCE(x, y)</li>
 *   <li>DATE_FORMAT(expr, '%Y-%m-%d') to TO_CHAR(expr, 'YYYY-MM-DD')</li>
 *   <li>DATE_ADD(expr, INTERVAL n UNIT) to (expr + (n) * INTERVAL '1 UNIT')</li>
 *   <li>`identifier` to identifier (remove backticks)</li>
 *   <li>!(expr) to NOT (expr)</li>
 *   <li>LIMIT offset, count to LIMIT count OFFSET offset</li>
 *   <li>ON DUPLICATE KEY UPDATE to ON CONFLICT (...) DO UPDATE SET</li>
 * </ul>
 */
@Intercepts({
        @Signature(type = StatementHandler.class, method = "prepare", args = {Connection.class, Integer.class})
})
public class MySqlCompatibilityInterceptor implements Interceptor {

    // ---- function conversion ----

    private static final Pattern IFNULL_PATTERN = Pattern.compile(
            "\\bIFNULL\\s*\\(", Pattern.CASE_INSENSITIVE);

    private static final Pattern DATE_FORMAT_PATTERN = Pattern.compile(
            "\\bDATE_FORMAT\\s*\\(", Pattern.CASE_INSENSITIVE);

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

    private static final Pattern MYSQL_DATE_TOKEN_PATTERN = Pattern.compile("%[YymdHis]");

    private static final Pattern DATE_ADD_PATTERN = Pattern.compile(
            "\\bDATE_ADD\\s*\\(\\s*(.+?)\\s*,\\s*INTERVAL\\s+(.+?)\\s+(SECOND|MINUTE|HOUR|DAY|MONTH|YEAR)\\s*\\)",
            Pattern.CASE_INSENSITIVE);

    // ---- syntax conversion ----

    private static final Pattern BACKTICK_PATTERN = Pattern.compile("`([^`]+)`");

    private static final Pattern NOT_PATTERN = Pattern.compile("!\\s*\\(");

    // ---- LIMIT offset,count -> OFFSET offset LIMIT count ----
    // Use "OFFSET offset LIMIT count" order to preserve parameter binding positions.
    // (PostgreSQL allows OFFSET before LIMIT.)

    private static final Pattern LIMIT_OFFSET_PATTERN = Pattern.compile(
            "\\bLIMIT\\s+(\\S+)\\s*,\\s*(\\S+)\\s*$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);

    // ---- ON DUPLICATE KEY UPDATE conversion ----

    private static final Pattern ON_DUPLICATE_PATTERN = Pattern.compile(
            "\\bINSERT\\s+INTO\\s+(\\w+)\\s*\\((.+?)\\)\\s*VALUES\\s*\\((.+?)\\)\\s*ON\\s+DUPLICATE\\s+KEY\\s+UPDATE\\s+(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** xxl-job table -> unique conflict columns mapping */
    private static final Map<String, String> CONFLICT_COLUMNS = new HashMap<>();
    static {
        CONFLICT_COLUMNS.put("xxl_job_log_report", "trigger_day");
        CONFLICT_COLUMNS.put("xxl_job_registry", "registry_group, registry_key, registry_value");
    }

    public MySqlCompatibilityInterceptor() {
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        StatementHandler handler = (StatementHandler) invocation.getTarget();
        BoundSql boundSql = handler.getBoundSql();
        String originalSql = boundSql.getSql();

        String newSql = originalSql;

        // 1. backtick `col` -> col
        newSql = BACKTICK_PATTERN.matcher(newSql).replaceAll("$1");

        // 2. IFNULL -> COALESCE
        newSql = IFNULL_PATTERN.matcher(newSql).replaceAll("COALESCE(");

        // 3. DATE_FORMAT -> TO_CHAR + format token conversion
        newSql = convertDateFormat(newSql);

        // 4. DATE_ADD -> INTERVAL arithmetic
        newSql = convertDateAdd(newSql);

        // 5. !(expr) -> NOT (expr)
        newSql = NOT_PATTERN.matcher(newSql).replaceAll("NOT (");

        // 6. LIMIT offset,count -> OFFSET offset LIMIT count
        newSql = convertLimit(newSql);

        // 7. ON DUPLICATE KEY UPDATE -> ON CONFLICT ... DO UPDATE SET
        newSql = convertOnDuplicateKey(newSql);

        if (!originalSql.equals(newSql)) {
            Field sqlField = BoundSql.class.getDeclaredField("sql");
            sqlField.setAccessible(true);
            sqlField.set(boundSql, newSql);
        }

        return invocation.proceed();
    }

    private String convertDateFormat(String sql) {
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

    private String convertOnDuplicateKey(String sql) {
        Matcher m = ON_DUPLICATE_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        String tableName = m.group(1).trim();
        String insertCols = m.group(2);
        String insertVals = m.group(3);
        String updateClause = m.group(4).trim();

        // convert `col` = val to col = EXCLUDED.col style (strip backticks already done)
        String conflictCols = CONFLICT_COLUMNS.getOrDefault(tableName, "");
        if (conflictCols.isEmpty()) {
            return sql;
        }

        // rebuild: INSERT INTO table (cols) VALUES (vals) ON CONFLICT (uniqueCols) DO UPDATE SET assignments
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ").append(tableName).append(" (").append(insertCols).append(") VALUES (").append(insertVals).append(")");
        sb.append(" ON CONFLICT (").append(conflictCols).append(") DO UPDATE SET ").append(updateClause);
        return sb.toString();
    }

    private String convertLimit(String sql) {
        Matcher m = LIMIT_OFFSET_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        StringBuffer sb = new StringBuffer();
        m.reset();
        while (m.find()) {
            String offset = m.group(1);
            String count = m.group(2);
            // Keep original param order: OFFSET offset LIMIT count
            m.appendReplacement(sb, Matcher.quoteReplacement("OFFSET " + offset + " LIMIT " + count));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String convertDateAdd(String sql) {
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
