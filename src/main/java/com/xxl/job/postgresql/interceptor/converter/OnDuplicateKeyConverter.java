package com.xxl.job.postgresql.interceptor.converter;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Convert MySQL ON DUPLICATE KEY UPDATE to PostgreSQL ON CONFLICT (...) DO UPDATE SET
 */
public class OnDuplicateKeyConverter implements SqlConverter {

    private static final Pattern ON_DUPLICATE_PATTERN = Pattern.compile(
            "\\bINSERT\\s+INTO\\s+(\\w+)\\s*\\((.+?)\\)\\s*VALUES\\s*\\((.+?)\\)\\s*ON\\s+DUPLICATE\\s+KEY\\s+UPDATE\\s+(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** xxl-job table -> unique conflict columns mapping */
    private static final Map<String, String> CONFLICT_COLUMNS = new HashMap<>();

    static {
        CONFLICT_COLUMNS.put("xxl_job_log_report", "trigger_day");
        CONFLICT_COLUMNS.put("xxl_job_registry", "registry_group, registry_key, registry_value");
    }

    @Override
    public String convert(String sql) {
        Matcher m = ON_DUPLICATE_PATTERN.matcher(sql);
        if (!m.find()) {
            return sql;
        }
        String tableName = m.group(1).trim();
        String insertCols = m.group(2);
        String insertVals = m.group(3);
        String updateClause = m.group(4).trim();

        String conflictCols = CONFLICT_COLUMNS.getOrDefault(tableName, "");
        if (conflictCols.isEmpty()) {
            return sql;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ").append(tableName)
                .append(" (").append(insertCols).append(") VALUES (").append(insertVals).append(")")
                .append(" ON CONFLICT (").append(conflictCols).append(") DO UPDATE SET ").append(updateClause);
        return sb.toString();
    }
}
