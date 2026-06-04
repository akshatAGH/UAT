/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.ai.service;

import com.upheadmanagment.millmitra.ai.config.AiFeatureKeys;
import com.upheadmanagment.millmitra.core.ConditionalOnFeature;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Executes read-only SELECT queries against the application datasource.
 * All write/DDL statements are rejected before execution; runs inside a read-only transaction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnFeature(AiFeatureKeys.CHAT_ENABLED)
public class AiSqlQueryService {

    private static final int MAX_RESULT_ROWS = 100;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public String runReadOnlyQuery(String query) {
        String sanitized = AiSqlQueryValidator.sanitize(query);

        log.info("[AI] SQL received: {}", sanitized);

        Optional<String> validationError = AiSqlQueryValidator.validate(sanitized);
        if (validationError.isPresent()) {
            log.warn("[AI] SQL rejected — {} | query: {}", validationError.get(), sanitized);
            return validationError.get();
        }

        log.info("[AI] Executing SQL (read-only): {}", sanitized);

        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sanitized);
            int totalRows = rows.size();
            boolean truncated = totalRows > MAX_RESULT_ROWS;
            if (truncated) {
                rows = rows.subList(0, MAX_RESULT_ROWS);
            }
            log.info("[AI] SQL returned {} row(s){}", totalRows, truncated ? " (truncated to " + MAX_RESULT_ROWS + ")" : "");
            if (truncated) {
                return objectMapper.writeValueAsString(Map.of(
                        "rows", rows,
                        "truncated", true,
                        "totalRows", totalRows,
                        "message", "Result capped at " + MAX_RESULT_ROWS + " rows. Use LIMIT in SQL for large lists."
                ));
            }
            return objectMapper.writeValueAsString(rows);
        } catch (JsonProcessingException e) {
            return "SQL Error: Failed to serialize query results.";
        } catch (Exception e) {
            log.warn("[AI] SQL failed: {}", e.getMessage());
            return "SQL Error: " + e.getMessage();
        }
    }
}
