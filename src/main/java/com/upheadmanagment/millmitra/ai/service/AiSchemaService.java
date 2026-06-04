/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.service;

import com.upheadmanagment.millmitra.ai.config.AiFeatureKeys;
import com.upheadmanagment.millmitra.core.ConditionalOnFeature;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;

/**
 * Loads MySQL schema metadata from the application's datasource (same DB as JPA).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnFeature(AiFeatureKeys.CHAT_ENABLED)
public class AiSchemaService {

    private static final String SCHEMA_SQL = """
            SELECT TABLE_NAME, COLUMN_NAME, DATA_TYPE
            FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME NOT LIKE '%_aud'
            ORDER BY TABLE_NAME, ORDINAL_POSITION
            """;

    private final JdbcTemplate jdbcTemplate;

    private volatile String cachedSchema = "";

    @PostConstruct
    void loadSchemaAtStartup() {
        refreshSchema();
    }

    public String getSchemaDescription() {
        if (cachedSchema.isBlank()) {
            refreshSchema();
        }
        return cachedSchema;
    }

    public void refreshSchema() {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(SCHEMA_SQL);
            StringBuilder schema = new StringBuilder();
            String currentTable = "";
            for (Map<String, Object> row : rows) {
                String tableName = String.valueOf(row.get("TABLE_NAME"));
                if (!tableName.equals(currentTable)) {
                    schema.append("\nTable: ").append(tableName).append("\n");
                    currentTable = tableName;
                }
                String columnName = String.valueOf(row.get("COLUMN_NAME"));
                schema.append("- ")
                        .append(columnName)
                        .append(" (")
                        .append(row.get("DATA_TYPE"))
                        .append(")");
                if ("deleted".equals(columnName)) {
                    schema.append(" — JSON boolean string; active rows: deleted = 'false'");
                }
                schema.append("\n");
            }
            cachedSchema = schema.isEmpty() ? "No tables found in database." : schema.toString();
            log.info("[AI] Database schema loaded ({} tables referenced)", rows.stream()
                    .map(r -> String.valueOf(r.get("TABLE_NAME")))
                    .distinct()
                    .count());
        } catch (Exception e) {
            log.error("[AI] Failed to fetch database schema: {}", e.getMessage());
            cachedSchema = "Schema could not be loaded.";
        }
    }
}
