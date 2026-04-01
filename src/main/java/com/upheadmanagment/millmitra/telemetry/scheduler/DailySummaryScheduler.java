/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.scheduler;

import com.upheadmanagment.millmitra.telemetry.entity.DailyFeatureSummary;
import com.upheadmanagment.millmitra.telemetry.entity.FeatureUsageLog;
import com.upheadmanagment.millmitra.telemetry.repository.DailySummaryRepository;
import com.upheadmanagment.millmitra.telemetry.repository.FeatureUsageRepository;
import com.upheadmanagment.millmitra.telemetry.service.AnomalyDetectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Nightly cron job that aggregates the previous day's raw telemetry logs
 * into {@link DailyFeatureSummary} rows, then triggers anomaly detection.
 *
 * <h3>Schedule</h3>
 * Runs at <strong>00:05 AM</strong> every day (IST — configured globally in
 * {@code MillMitraApplication}).
 *
 * <h3>Algorithm</h3>
 * <ol>
 *   <li>Find all distinct feature ids that had at least one log entry yesterday.</li>
 *   <li>For each feature, page through its logs in batches of 500 to avoid OOM.</li>
 *   <li>Compute: totalCount, successCount, avgDurationMs, errorRate, errorCategorySummary.</li>
 *   <li>Upsert a {@link DailyFeatureSummary} row (idempotent re-runs safe).</li>
 *   <li>Delegate to {@link AnomalyDetectionService} to flag anomalies.</li>
 *   <li>Purge raw logs older than 30 days (data-retention policy).</li>
 * </ol>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DailySummaryScheduler {

    private static final int BATCH_SIZE = 500;

    /** Raw log retention window (days). Logs older than this are deleted. */
    private static final int LOG_RETENTION_DAYS = 30;

    private final FeatureUsageRepository featureUsageRepository;
    private final DailySummaryRepository dailySummaryRepository;
    private final AnomalyDetectionService anomalyDetectionService;

    /**
     * Main scheduled entry point — aggregates logs for {@code T-1} day.
     * Cron: {@code 0 5 0 * * ?} → 00:05 AM every day.
     */
    @Scheduled(cron = "0 5 0 * * ?")
    @Transactional
    public void calculateDailySummary() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        log.info("[Telemetry-Scheduler] Starting daily aggregation for date: {}", yesterday);

        try {
            aggregateForDate(yesterday);
            purgeOldLogs();
            log.info("[Telemetry-Scheduler] Aggregation complete for date: {}", yesterday);
        } catch (Exception ex) {
            log.error("[Telemetry-Scheduler] Aggregation failed for date {}: {}", yesterday, ex.getMessage(), ex);
        }
    }

    // ─── Core Aggregation ──────────────────────────────────────────────────────

    /**
     * Aggregates all feature logs for the given date.
     * Can be called directly for back-filling historical data.
     *
     * @param date the date to aggregate (exclusive upper bound is date+1 at 00:00)
     */
    public void aggregateForDate(LocalDate date) {
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to   = date.plusDays(1).atStartOfDay();

        List<String> featureIds = featureUsageRepository.findDistinctFeatureIdsBetween(from, to);
        log.info("[Telemetry-Scheduler] Found {} distinct features for {}", featureIds.size(), date);

        for (String featureId : featureIds) {
            try {
                aggregateFeature(featureId, date, from, to);
            } catch (Exception ex) {
                log.error("[Telemetry-Scheduler] Failed aggregating feature '{}' for date {}: {}",
                        featureId, date, ex.getMessage(), ex);
            }
        }
    }

    /**
     * Aggregates logs for a single feature on a single date.
     */
    private void aggregateFeature(String featureId, LocalDate date,
                                   LocalDateTime from, LocalDateTime to) {

        // ── Batch-read logs ───────────────────────────────────────────────────
        List<FeatureUsageLog> allLogs = new ArrayList<>();
        int pageNum = 0;
        Page<FeatureUsageLog> page;

        do {
            page = featureUsageRepository.findByFeatureIdAndTimestampBetween(
                    featureId, from, to, PageRequest.of(pageNum++, BATCH_SIZE));
            allLogs.addAll(page.getContent());
        } while (page.hasNext());

        if (allLogs.isEmpty()) return;

        // ── Compute metrics ───────────────────────────────────────────────────
        long totalCount   = allLogs.size();
        long successCount = allLogs.stream().filter(FeatureUsageLog::isSuccess).count();

        OptionalDouble avgDuration = allLogs.stream()
                .filter(l -> l.getDurationMs() != null)
                .mapToLong(FeatureUsageLog::getDurationMs)
                .average();

        double errorRate = totalCount > 0
                ? (double)(totalCount - successCount) / totalCount
                : 0.0;

        List<FeatureUsageLog> failedLogs = allLogs.stream()
                .filter(l -> !l.isSuccess())
                .toList();

        String errorCategorySummary = anomalyDetectionService.categorizeErrors(failedLogs);

        // ── Upsert summary row ────────────────────────────────────────────────
        DailyFeatureSummary summary = dailySummaryRepository
                .findBySummaryDateAndFeatureId(date, featureId)
                .orElse(DailyFeatureSummary.builder()
                        .summaryDate(date)
                        .featureId(featureId)
                        .build());

        summary.setTotalCount(totalCount);
        summary.setSuccessCount(successCount);
        summary.setAvgDurationMs(avgDuration.isPresent() ? avgDuration.getAsDouble() : null);
        summary.setErrorRate(errorRate);
        summary.setErrorCategorySummary(errorCategorySummary);
        summary.setAnomaly(false);        // reset before detection
        summary.setRecommendation(null);  // reset before detection

        DailyFeatureSummary saved = dailySummaryRepository.save(summary);

        // ── Run anomaly detection ─────────────────────────────────────────────
        anomalyDetectionService.analyzeAndFlag(saved);
        dailySummaryRepository.save(saved); // persist anomaly flag + recommendation

        log.info("[Telemetry-Scheduler] feature='{}' date={} total={} success={} errorRate={}% avgMs={} anomaly={}",
                featureId, date, totalCount, successCount,
                String.format("%.2f", errorRate * 100),
                String.format("%.1f", avgDuration.isPresent() ? avgDuration.getAsDouble() : 0.0),
                saved.isAnomaly());
    }

    // ─── Data Retention ────────────────────────────────────────────────────────

    /**
     * Deletes raw {@code feature_usage_logs} older than {@value #LOG_RETENTION_DAYS} days.
     */
    @Transactional
    public void purgeOldLogs() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(LOG_RETENTION_DAYS);
        int deleted = featureUsageRepository.deleteOlderThan(cutoff);
        log.info("[Telemetry-Scheduler] Purged {} raw log entries older than {} days.", deleted, LOG_RETENTION_DAYS);
    }
}

