package com.xxl.job.postgresql;

import com.xxl.job.postgresql.interceptor.MySqlCompatibilityInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

/**
 * PostgreSQL compatibility auto-configuration.
 * <p>
 * Registers MyBatis interceptor for MySQL SQL to PostgreSQL SQL conversion,
 * and scans config package for DataSourceConfig (env-driven datasource).
 * <p>
 * Just add xxl-job-postgresql-starter dependency to activate.
 */
@AutoConfiguration
@ComponentScan("com.xxl.job.postgresql")
public class PostgreSqlAutoConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(PostgreSqlAutoConfiguration.class);

    @Bean
    public MySqlCompatibilityInterceptor mySqlCompatibilityInterceptor() {
        logger.info("Registering MySQL to PostgreSQL SQL compatibility interceptor");
        return new MySqlCompatibilityInterceptor();
    }
}
