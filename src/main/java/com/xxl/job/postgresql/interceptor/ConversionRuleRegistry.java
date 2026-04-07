package com.xxl.job.postgresql.interceptor;

import com.xxl.job.postgresql.interceptor.converter.*;

import java.util.*;

/**
 * Registry that maps each mapper method to the set of {@link SqlConverter}s it requires.
 * <p>
 * Methods NOT in this registry need zero conversion and are passed through.
 */
public final class ConversionRuleRegistry {

    private static final Map<String, List<SqlConverter>> RULES = new HashMap<>();

    // Shared converter instances (all stateless & thread-safe)
    private static final SqlConverter BACKTICK       = new BacktickConverter();
    private static final SqlConverter IFNULL         = new IfNullConverter();
    private static final SqlConverter DATE_FORMAT    = new DateFormatConverter();
    private static final SqlConverter DATE_ADD       = new DateAddConverter();
    private static final SqlConverter NOT_EXPR       = new NotExprConverter();
    private static final SqlConverter LIMIT_OFFSET   = new LimitOffsetConverter();
    private static final SqlConverter ON_DUPLICATE   = new OnDuplicateKeyConverter();

    static {
        // --- XxlJobInfoMapper ---
        register("XxlJobInfoMapper.pageList",                   LIMIT_OFFSET);

        // --- XxlJobLogMapper ---
        register("XxlJobLogMapper.pageList",                    LIMIT_OFFSET);
        register("XxlJobLogMapper.save",                        BACKTICK);
        register("XxlJobLogMapper.updateTriggerInfo",           BACKTICK);
        register("XxlJobLogMapper.updateHandleInfo",            BACKTICK);
        register("XxlJobLogMapper.findLogReport",               IFNULL);
        register("XxlJobLogMapper.findClearLogIds",             LIMIT_OFFSET);
        register("XxlJobLogMapper.findFailJobLogIds",           BACKTICK, NOT_EXPR);
        register("XxlJobLogMapper.updateAlarmStatus",           BACKTICK);

        // --- XxlJobRegistryMapper ---
        register("XxlJobRegistryMapper.findDead",               DATE_ADD);
        register("XxlJobRegistryMapper.findAll",                DATE_ADD);
        register("XxlJobRegistryMapper.registrySaveOrUpdate",   BACKTICK, ON_DUPLICATE);

        // --- XxlJobLogReportMapper ---
        register("XxlJobLogReportMapper.saveOrUpdate",          BACKTICK, ON_DUPLICATE);

        // --- XxlJobGroupMapper ---
        register("XxlJobGroupMapper.save",                      BACKTICK);
        register("XxlJobGroupMapper.update",                    BACKTICK);
        register("XxlJobGroupMapper.pageList",                  LIMIT_OFFSET);

        // --- XxlJobUserMapper ---
        register("XxlJobUserMapper.pageList",                   LIMIT_OFFSET);

        // --- XxlJobLogGlueMapper ---
        register("XxlJobLogGlueMapper.save",                    BACKTICK);
        register("XxlJobLogGlueMapper.removeOld",               BACKTICK, LIMIT_OFFSET);
        register("XxlJobLogGlueMapper.deleteByJobId",           BACKTICK);
    }

    private ConversionRuleRegistry() {
    }

    /**
     * Lookup the converters for a given mapper method.
     *
     * @param shortId e.g. "XxlJobLogMapper.findLogReport"
     * @return the list of converters, or {@code null} if no conversion needed
     */
    public static List<SqlConverter> getConverters(String shortId) {
        return RULES.get(shortId);
    }

    private static void register(String id, SqlConverter... converters) {
        RULES.put(id, Collections.unmodifiableList(Arrays.asList(converters)));
    }
}
