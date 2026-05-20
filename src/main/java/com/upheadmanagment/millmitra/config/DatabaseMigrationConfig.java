package com.upheadmanagment.millmitra.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class DatabaseMigrationConfig {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseMigrationConfig.class);

    @Bean
    public CommandLineRunner migrateDeliveryChallanStatusColumn(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                logger.info("Checking and updating delivery_challan status column type to VARCHAR(20)...");
                jdbcTemplate.execute("ALTER TABLE delivery_challan MODIFY status VARCHAR(20)");
                jdbcTemplate.execute("ALTER TABLE delivery_challan_aud MODIFY status VARCHAR(20)");
                logger.info("Successfully updated status columns to VARCHAR(20)");
            } catch (Exception e) {
                logger.warn("Could not alter delivery_challan status column. It may have already been altered or table does not exist: {}", e.getMessage());
            }
        };
    }
}
