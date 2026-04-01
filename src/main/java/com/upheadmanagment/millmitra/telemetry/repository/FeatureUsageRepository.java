/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.repository;

import com.upheadmanagment.millmitra.telemetry.dto.FeatureAggRow;
import com.upheadmanagment.millmitra.telemetry.entity.FeatureUsageLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Spring Data JPA repository for {@link FeatureUsageLog}.
 *
 * @author Uphead Management
 * @since 1.0
 */
@Repository
public interface FeatureUsageRepository extends JpaRepository<FeatureUsageLog, Long> {

    /**
     * Fetches all log entries for a given feature within a time window (paginated
     * to support batch aggregation without OOM risk).
     */
    @Query("""
           SELECT f FROM FeatureUsageLog f
           WHERE f.featureId = :featureId
             AND f.timestamp >= :from
             AND f.timestamp < :to
           ORDER BY f.timestamp ASC
           """)
    Page<FeatureUsageLog> findByFeatureIdAndTimestampBetween(
            @Param("featureId") String featureId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    /**
     * Fetches all log entries within a time window (paginated).
     */
    @Query("""
           SELECT f FROM FeatureUsageLog f
           WHERE f.timestamp >= :from
             AND f.timestamp < :to
           ORDER BY f.featureId ASC, f.timestamp ASC
           """)
    Page<FeatureUsageLog> findAllByTimestampBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    /**
     * Returns the distinct feature ids that have at least one log entry in
     * the given time range — used by the scheduler to know what to aggregate.
     */
    @Query("""
           SELECT DISTINCT f.featureId FROM FeatureUsageLog f
           WHERE f.timestamp >= :from
             AND f.timestamp < :to
           """)
    List<String> findDistinctFeatureIdsBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    /**
     * Deletes raw logs older than the supplied cutoff (data-retention cleanup).
     */
    @Modifying
    @Query("DELETE FROM FeatureUsageLog f WHERE f.timestamp < :cutoff")
    int deleteOlderThan(@Param("cutoff") LocalDateTime cutoff);

    /**
     * Real-time aggregation grouped by (userId, featureId) for a given time window.
     * Includes MIN/MAX timestamp for first/last usage and MAX clientIp for anonymous identification.
     */
    @Query("""
           SELECT new com.upheadmanagment.millmitra.telemetry.dto.FeatureAggRow(
               f.userId,
               f.featureId,
               COUNT(f),
               SUM(CASE WHEN f.success = true THEN 1L ELSE 0L END),
               AVG(f.durationMs),
               MIN(f.timestamp),
               MAX(f.timestamp),
               MAX(f.clientIp)
           )
           FROM FeatureUsageLog f
           WHERE f.timestamp >= :from
             AND f.timestamp < :to
           GROUP BY f.userId, f.featureId
           ORDER BY f.userId ASC, f.featureId ASC
           """)
    List<FeatureAggRow> aggregateByUserAndFeature(
            @Param("from") LocalDateTime from,
            @Param("to")   LocalDateTime to);

    /**
     * Returns error counts grouped by (userId, featureId, errorCategory) for a time window.
     * Each row is Object[]: [userId (Long), featureId (String), errorCategory (String), count (Long)]
     * Used to build errorCategorySummary in the real-time summary endpoint.
     */
    @Query(value = """
           SELECT
               f.user_id,
               f.feature_id,
               CASE
                   WHEN LOWER(COALESCE(f.error_message,'')) REGEXP 'timeout|connection|socket|unavailable|network|hikari'
                       THEN 'INFRASTRUCTURE'
                   WHEN LOWER(COALESCE(f.error_message,'')) REGEXP 'nullpointer|classcast|constraint|illegal|index out'
                       THEN 'CODE_BUG'
                   WHEN LOWER(COALESCE(f.error_message,'')) REGEXP 'validation|not found|bad request|invalid|missing|required'
                       THEN 'USER_INPUT'
                   ELSE 'UNKNOWN'
               END AS error_category,
               COUNT(*) AS cnt
           FROM feature_usage_logs f
           WHERE f.is_success = 0
             AND f.timestamp >= :from
             AND f.timestamp < :to
           GROUP BY f.user_id, f.feature_id, error_category
           ORDER BY f.user_id, f.feature_id, cnt DESC
           """, nativeQuery = true)
    List<Object[]> countErrorsByCategory(
            @Param("from") LocalDateTime from,
            @Param("to")   LocalDateTime to);
}
