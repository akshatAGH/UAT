/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.service;

import com.upheadmanagment.millmitra.telemetry.entity.DailyFeatureSummary;
import com.upheadmanagment.millmitra.telemetry.entity.FeatureUsageLog;
import com.upheadmanagment.millmitra.telemetry.repository.DailySummaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * <h2>R&amp;D Innovation Layer — Anomaly Detection &amp; Root Cause Analysis</h2>
 *
 * <p>This service implements three research-grade algorithms on top of the raw
 * daily telemetry summaries:</p>
 * <ol>
 *   <li><strong>Dynamic Baseline Learning</strong> — Uses a 7-day rolling window
 *       (mean + 2σ) to identify statistically significant performance degradations
 *       without relying on brittle hard-coded thresholds.</li>
 *   <li><strong>Automated Root Cause Categorisation</strong> — Performs keyword-based
 *       NLP analysis on error messages to classify failures into:
 *       {@code INFRASTRUCTURE}, {@code CODE_BUG}, or {@code USER_INPUT}.</li>
 *   <li><strong>Self-Healing Recommendations</strong> — Maps the detected anomaly
 *       type and root-cause category to a prescriptive human-readable recommendation.</li>
 * </ol>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnomalyDetectionService {

    /** Number of standard deviations above the mean required to flag an anomaly. */
    private static final double ANOMALY_THRESHOLD_SIGMA = 2.0;

    /** Minimum number of historical data points required for a meaningful baseline. */
    private static final int MIN_BASELINE_DAYS = 3;

    /** Number of days in the rolling baseline window. */
    private static final int BASELINE_WINDOW_DAYS = 7;

    private final DailySummaryRepository dailySummaryRepository;

    @Autowired
    private AlertService alertService;

    // ═══════════════════════════════════════════════════════════════════════════
    // 1. DYNAMIC BASELINE LEARNING (2-Sigma Anomaly Detection)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Checks a freshly created {@link DailyFeatureSummary} against the 7-day rolling
     * baseline. Mutates {@code summary} in-place (sets {@code anomaly} flag and
     * {@code recommendation}) and triggers an alert if a breach is detected.
     *
     * @param summary the newly created summary for the date just aggregated
     */
    public void analyzeAndFlag(DailyFeatureSummary summary) {
        String featureId = summary.getFeatureId();
        LocalDate today = summary.getSummaryDate();

        List<DailyFeatureSummary> baseline = dailySummaryRepository
                .findByFeatureIdAndDateRange(
                        featureId,
                        today.minusDays(BASELINE_WINDOW_DAYS),
                        today   // exclusive upper bound → excludes today
                );

        if (baseline.size() < MIN_BASELINE_DAYS) {
            log.debug("[Anomaly] Insufficient baseline ({} days) for feature '{}'. Skipping check.",
                    baseline.size(), featureId);
            return;
        }

        boolean durationAnomaly  = checkMetricAnomaly(
                baseline.stream().map(DailyFeatureSummary::getAvgDurationMs).filter(Objects::nonNull).collect(Collectors.toList()),
                summary.getAvgDurationMs(),
                featureId, "avgDurationMs");

        boolean errorRateAnomaly = checkMetricAnomaly(
                baseline.stream().map(DailyFeatureSummary::getErrorRate).filter(Objects::nonNull).collect(Collectors.toList()),
                summary.getErrorRate(),
                featureId, "errorRate");

        if (durationAnomaly || errorRateAnomaly) {
            summary.setAnomaly(true);
            String recommendation = buildRecommendation(durationAnomaly, errorRateAnomaly, summary.getErrorCategorySummary());
            summary.setRecommendation(recommendation);
            alertService.triggerAlert(featureId, today, durationAnomaly, errorRateAnomaly, recommendation);
        }
    }

    /**
     * Returns {@code true} if {@code currentValue} exceeds {@code mean + 2σ} of the
     * provided historical series.
     */
    private boolean checkMetricAnomaly(List<Double> historicalValues, Double currentValue,
                                       String featureId, String metricName) {
        if (currentValue == null || historicalValues.size() < MIN_BASELINE_DAYS) return false;

        double mean = historicalValues.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = historicalValues.stream()
                .mapToDouble(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0);
        double stdDev = Math.sqrt(variance);
        double upperThreshold = mean + (ANOMALY_THRESHOLD_SIGMA * stdDev);

        boolean anomaly = currentValue > upperThreshold;
        if (anomaly) {
            log.warn("[Anomaly] Feature='{}' metric='{}' BREACHED 2σ threshold. " +
                    "current={}, mean={}, stdDev={}, threshold={}",
                    featureId, metricName,
                    String.format("%.2f", currentValue),
                    String.format("%.2f", mean),
                    String.format("%.2f", stdDev),
                    String.format("%.2f", upperThreshold));
        }
        return anomaly;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // 2. AUTOMATED ROOT CAUSE CATEGORISATION (Keyword NLP)
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Analyses a batch of failed {@link FeatureUsageLog} records and returns a
     * summarised category string suitable for storing in
     * {@link DailyFeatureSummary#getErrorCategorySummary()}.
     *
     * <p>Example output: {@code "INFRASTRUCTURE:5, CODE_BUG:3, USER_INPUT:2"}</p>
     *
     * @param failedLogs logs where {@code success == false}
     * @return formatted category summary
     */
    public String categorizeErrors(List<FeatureUsageLog> failedLogs) {
        Map<ErrorCategory, Long> counts = failedLogs.stream()
                .filter(l -> !l.isSuccess())
                .collect(Collectors.groupingBy(
                        l -> classifyError(l.getErrorMessage()),
                        Collectors.counting()
                ));

        if (counts.isEmpty()) return null;

        return counts.entrySet().stream()
                .sorted(Map.Entry.<ErrorCategory, Long>comparingByValue().reversed())
                .map(e -> e.getKey().name() + ":" + e.getValue())
                .collect(Collectors.joining(", "));
    }

    /**
     * Classifies a single error message into a root-cause category using keyword matching.
     */
    private ErrorCategory classifyError(String errorMessage) {
        if (errorMessage == null || errorMessage.isBlank()) return ErrorCategory.UNKNOWN;
        String lower = errorMessage.toLowerCase();

        if (lower.contains("timeout") || lower.contains("connection") ||
            lower.contains("socket") || lower.contains("unavailable") ||
            lower.contains("network") || lower.contains("hikari")) {
            return ErrorCategory.INFRASTRUCTURE;
        }
        if (lower.contains("nullpointer") || lower.contains("classcast") ||
            lower.contains("constraintviolation") || lower.contains("stacktrace") ||
            lower.contains("illegal") || lower.contains("index out of")) {
            return ErrorCategory.CODE_BUG;
        }
        if (lower.contains("validation") || lower.contains("not found") ||
            lower.contains("bad request") || lower.contains("invalid") ||
            lower.contains("missing") || lower.contains("required")) {
            return ErrorCategory.USER_INPUT;
        }
        return ErrorCategory.UNKNOWN;
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // 3. SELF-HEALING RECOMMENDATIONS
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Generates a prescriptive recommendation string based on which metrics are
     * anomalous and the dominant error category in the daily summary.
     */
    private String buildRecommendation(boolean durationAnomaly, boolean errorRateAnomaly,
                                       String errorCategorySummary) {
        ErrorCategory dominantCategory = parseDominantCategory(errorCategorySummary);

        if (durationAnomaly && dominantCategory == ErrorCategory.INFRASTRUCTURE) {
            return "Detected DB/network latency spike. Recommend checking HikariCP connection pool size, " +
                   "slow-query logs, and database indexes. Consider scaling the read-replica.";
        }
        if (durationAnomaly && dominantCategory == ErrorCategory.CODE_BUG) {
            return "High latency combined with code-level errors. Review recent deployments for regressions, " +
                   "inefficient algorithms (O(n²) loops), or missing database indexes.";
        }
        if (errorRateAnomaly && dominantCategory == ErrorCategory.USER_INPUT) {
            return "High validation failure rate. Review recent frontend or API contract changes. " +
                   "Consider improving field validation messages or adding client-side guards.";
        }
        if (errorRateAnomaly && dominantCategory == ErrorCategory.INFRASTRUCTURE) {
            return "High error rate with infrastructure symptoms. Verify external service health, " +
                   "database availability, and check for OOM/GC pressure on the application server.";
        }
        if (durationAnomaly) {
            return "Elevated response latency detected. Profile the endpoint with APM tools and " +
                   "review any recent changes to business logic or database queries.";
        }
        if (errorRateAnomaly) {
            return "Elevated error rate detected. Review application logs for the affected time window " +
                   "and correlate with any recent code deployments or configuration changes.";
        }
        return "Anomaly detected. Please review logs and metrics for the affected feature.";
    }

    /** Extracts the category with the highest count from a summary string. */
    private ErrorCategory parseDominantCategory(String categorySummary) {
        if (categorySummary == null || categorySummary.isBlank()) return ErrorCategory.UNKNOWN;
        try {
            return Arrays.stream(categorySummary.split(",\\s*"))
                    .map(part -> part.split(":"))
                    .filter(pair -> pair.length == 2)
                    .max(Comparator.comparingLong(pair -> Long.parseLong(pair[1].trim())))
                    .map(pair -> ErrorCategory.valueOf(pair[0].trim()))
                    .orElse(ErrorCategory.UNKNOWN);
        } catch (Exception ex) {
            return ErrorCategory.UNKNOWN;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // INNER ENUM
    // ═══════════════════════════════════════════════════════════════════════════

    /** Enumeration of root-cause error categories. */
    public enum ErrorCategory {
        INFRASTRUCTURE,
        CODE_BUG,
        USER_INPUT,
        UNKNOWN
    }
}

