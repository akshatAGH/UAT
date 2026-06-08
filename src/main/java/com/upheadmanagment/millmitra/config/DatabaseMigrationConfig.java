/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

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
    public CommandLineRunner migrateTallyVoucherNumberColumns(JdbcTemplate jdbcTemplate) {
        return args -> {
            String[] tables = {
                    "inbound_details", "inbound_details_aud",
                    "dispatch_delivery", "dispatch_delivery_aud",
                    "purchase_order", "purchase_order_aud"
            };
            for (String table : tables) {
                try {
                    Integer columnExists = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM information_schema.COLUMNS "
                                    + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'tally_voucher_number'",
                            Integer.class, table);
                    if (columnExists == null || columnExists == 0) {
                        logger.info("Adding tally_voucher_number column to {}...", table);
                        jdbcTemplate.execute(
                                "ALTER TABLE " + table + " ADD COLUMN tally_voucher_number VARCHAR(255)");
                    }
                } catch (Exception e) {
                    logger.warn("Could not add tally_voucher_number to {}: {}", table, e.getMessage());
                }
            }
        };
    }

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
