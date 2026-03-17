/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.repository;

import com.upheadmanagment.millmitra.telemetry.entity.DailyFeatureSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link DailyFeatureSummary}.
 *
 * @author Uphead Management
 * @since 1.0
 */
@Repository
public interface DailySummaryRepository extends JpaRepository<DailyFeatureSummary, Long> {

    /** Finds an existing summary row for a specific date + feature combination. */
    Optional<DailyFeatureSummary> findBySummaryDateAndFeatureId(LocalDate summaryDate, String featureId);

    /** Finds all summaries for a given date — used by the admin API. */
    List<DailyFeatureSummary> findBySummaryDateOrderByFeatureIdAsc(LocalDate summaryDate);

    /**
     * Returns the last {@code N} days of summaries for a specific feature — used by
     * the anomaly-detection baseline calculation.
     */
    @Query("""
           SELECT d FROM DailyFeatureSummary d
           WHERE d.featureId = :featureId
             AND d.summaryDate >= :from
             AND d.summaryDate < :to
           ORDER BY d.summaryDate ASC
           """)
    List<DailyFeatureSummary> findByFeatureIdAndDateRange(
            @Param("featureId") String featureId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /** All summaries flagged as anomalies, ordered newest-first. */
    @Query("""
           SELECT d FROM DailyFeatureSummary d
           WHERE d.anomaly = true
           ORDER BY d.summaryDate DESC
           """)
    List<DailyFeatureSummary> findAllAnomalies();

    /** All anomalies on or after a given date. */
    @Query("""
           SELECT d FROM DailyFeatureSummary d
           WHERE d.anomaly = true
             AND d.summaryDate >= :since
           ORDER BY d.summaryDate DESC
           """)
    List<DailyFeatureSummary> findRecentAnomalies(@Param("since") LocalDate since);
}

