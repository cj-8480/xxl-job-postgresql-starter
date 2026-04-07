package com.xxl.job.postgresql.config;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * DataSource configuration that reads from environment variables.
 * <p>
 * Supported env vars:
 * <ul>
 *   <li>DB_JDBCURL  - JDBC URL (required, triggers activation)</li>
 *   <li>DB_UNAME    - username</li>
 *   <li>DB_UPASS    - password</li>
 *   <li>DB_DRIVER   - driver class name (default: org.postgresql.Driver)</li>
 * </ul>
 * <p>
 * Only activates when DB_JDBCURL env var is present.
 * When absent, falls back to Spring Boot standard spring.datasource.* config.
 */
@Configuration
@ConditionalOnProperty("DB_JDBCURL")
public class DataSourceConfig {

    private static final Logger logger = LoggerFactory.getLogger(DataSourceConfig.class);

    @Bean
    @Primary
    public DataSource dataSource() {
        String jdbcUrl = System.getenv("DB_JDBCURL");
        String username = System.getenv("DB_UNAME");
        String password = System.getenv("DB_UPASS");
        String driver = System.getenv("DB_DRIVER");
        if (driver == null || driver.isEmpty()) {
            driver = "org.postgresql.Driver";
        }

        logger.info("Creating PostgreSQL DataSource from env: DB_JDBCURL={}", jdbcUrl);

        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(jdbcUrl);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setDriverClassName(driver);
        ds.setMinimumIdle(10);
        ds.setMaximumPoolSize(30);
        ds.setAutoCommit(true);
        ds.setIdleTimeout(30000);
        ds.setPoolName("HikariCP");
        ds.setMaxLifetime(900000);
        ds.setConnectionTimeout(10000);
        ds.setConnectionTestQuery("SELECT 1");
        ds.setValidationTimeout(1000);
        return ds;
    }
}
