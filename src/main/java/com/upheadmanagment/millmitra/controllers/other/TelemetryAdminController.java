/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.other;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.telemetry.dto.FeatureAggRow;
import com.upheadmanagment.millmitra.telemetry.dto.FeatureStatsDTO;
import com.upheadmanagment.millmitra.telemetry.dto.UserFeatureUsageDTO;
import com.upheadmanagment.millmitra.telemetry.dto.UserSummaryDTO;
import com.upheadmanagment.millmitra.telemetry.entity.DailyFeatureSummary;
import com.upheadmanagment.millmitra.telemetry.repository.DailySummaryRepository;
import com.upheadmanagment.millmitra.telemetry.repository.FeatureUsageRepository;
import com.upheadmanagment.millmitra.telemetry.scheduler.DailySummaryScheduler;
import com.upheadmanagment.millmitra.telemetry.service.UserFeatureStatsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Admin REST endpoints for the Feature Usage Tracking & Health Monitoring system.
 *
 * <p>All responses follow the project-standard {@link GlobalResponse} wrapper.</p>
 * <p>Base URL: {@code /api/v2/mill-mitra/features}</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE)
@RequiredArgsConstructor
public class TelemetryAdminController {

    private final DailySummaryRepository dailySummaryRepository;
    private final FeatureUsageRepository featureUsageRepository;  // NEW — real-time query
    private final DailySummaryScheduler dailySummaryScheduler;
    private final UserFeatureStatsService userFeatureStatsService;
    private final UserRepo userRepo;                 // NEW — user name lookup

    // ─── Summary (real-time, grouped by user) ─────────────────────────────────

    /**
     * Returns feature usage for the requested date grouped by user + userName.
     * Reads directly from {@code feature_usage_logs} so <strong>today's data is always
     * visible</strong> without waiting for the nightly scheduler.
     *
     * <p>GET /api/v2/mill-mitra/features/summary?date=2026-03-17</p>
     */
    @GetMapping("/summary") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<List<UserSummaryDTO>>> getSummary(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        LocalDate target = (date != null) ? date : LocalDate.now();
        LocalDateTime from = target.atStartOfDay();
        LocalDateTime to = target.plusDays(1).atStartOfDay();

        log.debug("[Telemetry-API] Real-time summary for date: {}", target);

        // 1. Aggregate raw logs by (userId, featureId)
        List<FeatureAggRow> rows = featureUsageRepository.aggregateByUserAndFeature(from, to);

        // 2. Batch-load user details for all non-null userIds
        Set<Long> userIds = rows.stream()
                .filter(r -> r.getUserId() != null)
                .map(FeatureAggRow::getUserId)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userRepo
                .findByIdInAndDeletedFalse(new ArrayList<>(userIds))
                .stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 3. Fetch error-category breakdown in ONE query (null userId → -1L key)
        Map<String, String> errorCategoryMap = buildErrorCategoryMap(
                featureUsageRepository.countErrorsByCategory(from, to));

        // 4. Group rows by userId (-1L = anonymous bucket)
        Map<Long, List<FeatureAggRow>> grouped = rows.stream()
                .collect(Collectors.groupingBy(
                        r -> r.getUserId() != null ? r.getUserId() : -1L));

        List<UserSummaryDTO> result = grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> buildUserSummary(e.getKey(), e.getValue(), userMap, errorCategoryMap, target))
                .toList();

        return ResponseEntity.ok(
                GlobalResponse.of(HttpStatus.OK.value(), result, "Success"));
    }

    // ─── Alerts ───────────────────────────────────────────────────────────────

    /**
     * Returns anomaly alerts from the last 30 days, newest first.
     */
    @GetMapping("/alerts")
    public ResponseEntity<GlobalResponse<List<FeatureStatsDTO>>> getAlerts() {
        log.debug("[Telemetry-API] Anomaly alerts requested");
        LocalDate since = LocalDate.now().minusDays(30);
        List<FeatureStatsDTO> alerts = dailySummaryRepository
                .findRecentAnomalies(since).stream()
                .map(this::toDailyDTO)
                .toList();
        return ResponseEntity.ok(
                GlobalResponse.of(HttpStatus.OK.value(), alerts, "Success"));
    }

    // ─── Manual Back-fill ─────────────────────────────────────────────────────

    /**
     * Triggers a manual re-aggregation for the given date (DEVELOPER only).
     */
    @PostMapping("/backfill")
    @PreAuthorize("hasRole('DEVELOPER')")
    public ResponseEntity<GlobalResponse<Map<String, String>>> backfill(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        log.info("[Telemetry-API] Manual back-fill triggered for date: {}", date);
        dailySummaryScheduler.aggregateForDate(date);
        return ResponseEntity.ok(GlobalResponse.of(
                HttpStatus.OK.value(),
                Map.of("date", date.toString(), "status", "completed"),
                "Back-fill aggregation completed for date: " + date));
    }

    // ─── Per-user Endpoints ────────────────────────────────────────────────────

    /**
     * All features used by a user, most-used first.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<GlobalResponse<List<UserFeatureUsageDTO>>> getUserStats(
            @PathVariable Long userId) {
        log.debug("[Telemetry-API] User stats for userId={}", userId);
        return ResponseEntity.ok(GlobalResponse.of(
                HttpStatus.OK.value(),
                userFeatureStatsService.getUserStats(userId),
                "Success"));
    }

    /**
     * User's recently used features, newest first.
     */
    @GetMapping("/user/{userId}/recent")
    public ResponseEntity<GlobalResponse<List<UserFeatureUsageDTO>>> getUserRecentActivity(
            @PathVariable Long userId) {
        log.debug("[Telemetry-API] Recent activity for userId={}", userId);
        return ResponseEntity.ok(GlobalResponse.of(
                HttpStatus.OK.value(),
                userFeatureStatsService.getRecentActivityByUser(userId),
                "Success"));
    }

    /**
     * Full stats for one user + one feature.
     */
    @GetMapping("/user/{userId}/feature/{featureId}")
    public ResponseEntity<GlobalResponse<?>> getSingleUserFeatureStat(
            @PathVariable Long userId,
            @PathVariable String featureId) {
        log.debug("[Telemetry-API] Single stat: userId={}, feature={}", userId, featureId);
        UserFeatureUsageDTO dto =
                userFeatureStatsService.getSingleUserFeatureStat(userId, featureId);
        if (dto == null) {
            return ResponseEntity.ok(GlobalResponse.of(
                    HttpStatus.OK.value(), null,
                    "No data found for this user + feature combination."));
        }
        return ResponseEntity.ok(GlobalResponse.of(HttpStatus.OK.value(), dto, "Success"));
    }

    /**
     * Top N users for a given feature.
     */
    @GetMapping("/{featureId}/top-users")
    public ResponseEntity<GlobalResponse<List<UserFeatureUsageDTO>>> getTopUsersForFeature(
            @PathVariable String featureId,
            @RequestParam(defaultValue = "10") int topN) {
        log.debug("[Telemetry-API] Top {} users for feature={}", topN, featureId);
        return ResponseEntity.ok(GlobalResponse.of(
                HttpStatus.OK.value(),
                userFeatureStatsService.getFeatureTopUsers(featureId, topN),
                "Success"));
    }

    // ─── Builders ─────────────────────────────────────────────────────────────

    private UserSummaryDTO buildUserSummary(Long key,
                                            List<FeatureAggRow> featureRows,
                                            Map<Long, User> userMap,
                                            Map<String, String> errorCategoryMap,
                                            LocalDate targetDate) {
        boolean isAnonymous = key == -1L;
        User user = isAnonymous ? null : userMap.get(key);

        String userName = isAnonymous
                ? "Anonymous"
                : (user != null
                ? (user.getFirstName() + " " + user.getLastName()).trim()
                : "User#" + key);
        String userLogin = (user != null) ? user.getUsername() : null;

        String clientIp = featureRows.stream()
                .map(FeatureAggRow::getClientIp)
                .filter(ip -> ip != null && !ip.isBlank())
                .findFirst().orElse(null);

        long totalCalls = featureRows.stream().mapToLong(FeatureAggRow::getTotalCount).sum();

        // key for error category map is "<userId|null>_<featureId>"
        String userKey = (key == -1L ? "null" : key.toString());
        List<FeatureStatsDTO> features = featureRows.stream()
                .map(r -> toFeatureDTO(r, errorCategoryMap, userKey, targetDate))
                .sorted(Comparator.comparing(FeatureStatsDTO::getFeatureName))
                .toList();

        return UserSummaryDTO.builder()
                .userId(isAnonymous ? null : key)
                .userName(userName)
                .userLogin(userLogin)
                .clientIp(clientIp)
                .totalCallsAllFeatures(totalCalls)
                .features(features)
                .build();
    }

    /**
     * Maps one aggregate row to a FeatureStatsDTO with all computed fields.
     */
    private FeatureStatsDTO toFeatureDTO(FeatureAggRow r,
                                         Map<String, String> errorCategoryMap,
                                         String userKey,
                                         LocalDate targetDate) {
        long errorCount = r.getTotalCount() - r.getSuccessCount();
        double errorRate = r.getTotalCount() > 0
                ? (double) errorCount / r.getTotalCount() * 100.0 : 0.0;
        double successRate = 100.0 - errorRate;
        double avgMs = r.getAvgDurationMs() != null ? r.getAvgDurationMs() : 0.0;

        // Key = "<userId>_<featureId>" to support per-user error categories
        String categoryKey = userKey + "_" + r.getFeatureId();
        String errorCategorySummary = errorCount > 0
                ? errorCategoryMap.getOrDefault(categoryKey, "UNKNOWN:" + errorCount)
                : null;

        // Real-time rule-based recommendation (no historical baseline needed)
        String recommendation = buildLiveRecommendation(errorRate, avgMs, errorCount, r.getTotalCount());

        return FeatureStatsDTO.builder()
                .date(targetDate)
                .featureName(r.getFeatureId())
                .totalCalls(r.getTotalCount())
                .errorCount(errorCount)
                .successRatePercent(Math.round(successRate * 100.0) / 100.0)
                .avgLatencyMs(avgMs)
                .errorRatePercent(Math.round(errorRate * 100.0) / 100.0)
                .errorCategorySummary(errorCategorySummary)
                .recommendation(recommendation)
                .firstUsedAt(r.getFirstUsedAt())
                .lastUsedAt(r.getLastUsedAt())
                .build();
    }

    /**
     * Rule-based recommendation for real-time data.
     * No historical baseline required — thresholds are fixed.
     */
    private String buildLiveRecommendation(double errorRate, double avgMs,
                                           long errorCount, long totalCount) {
        if (errorCount == 0) return null;
        if (errorRate >= 50.0)
            return "CRITICAL: " + errorCount + "/" + totalCount + " calls failed ("
                    + String.format("%.0f", errorRate) + "%). Investigate immediately.";
        if (errorRate >= 20.0)
            return "WARNING: Elevated error rate " + String.format("%.0f", errorRate)
                    + "% (" + errorCount + " errors). Review logs.";
        if (avgMs > 3000)
            return "SLOW: Avg latency " + String.format("%.0f", avgMs) + "ms is very high. Profile the endpoint.";
        if (avgMs > 1500)
            return "NOTICE: Avg latency " + String.format("%.0f", avgMs) + "ms is elevated. Consider optimisation.";
        return "LOW: " + errorCount + " minor error(s) detected. Monitor.";
    }

    /**
     * Converts the raw Object[] rows from {@code countErrorsByCategory} into a
     * lookup map keyed by {@code "<userId>_<featureId>"}.
     *
     * <p>Each row: [user_id (Long|null), feature_id (String), category (String), count (Long)]</p>
     * <p>Output value example: {@code "CODE_BUG:3, USER_INPUT:1"}</p>
     */
    private Map<String, String> buildErrorCategoryMap(List<Object[]> rows) {
        // Intermediate: key → Map<category, count>
        Map<String, Map<String, Long>> intermediate = new LinkedHashMap<>();

        for (Object[] row : rows) {
            String userId = row[0] == null ? "null" : row[0].toString();
            String featureId = row[1] != null ? row[1].toString() : "UNKNOWN";
            String category = row[2] != null ? row[2].toString() : "UNKNOWN";
            long count = row[3] != null ? ((Number) row[3]).longValue() : 0L;

            String key = userId + "_" + featureId;
            intermediate.computeIfAbsent(key, k -> new LinkedHashMap<>())
                    .merge(category, count, Long::sum);
        }

        // Convert to summary strings e.g. "CODE_BUG:3, USER_INPUT:1"
        Map<String, String> result = new LinkedHashMap<>();
        intermediate.forEach((key, categoryMap) -> {
            String summary = categoryMap.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .map(e -> e.getKey() + ":" + e.getValue())
                    .collect(Collectors.joining(", "));
            result.put(key, summary);
        });
        return result;
    }

    /**
     * Maps a daily summary entity → FeatureStatsDTO (for alerts endpoint).
     */
    private FeatureStatsDTO toDailyDTO(DailyFeatureSummary s) {
        long errorCount = s.getTotalCount() - s.getSuccessCount();
        double successRate = s.getTotalCount() > 0
                ? (double) s.getSuccessCount() / s.getTotalCount() * 100.0 : 0.0;
        double errorRate = s.getErrorRate() != null ? s.getErrorRate() * 100.0 : 0.0;
        return FeatureStatsDTO.builder()
                .date(s.getSummaryDate())
                .featureName(s.getFeatureId())
                .totalCalls(s.getTotalCount())
                .errorCount(errorCount)
                .successRatePercent(Math.round(successRate * 100.0) / 100.0)
                .avgLatencyMs(s.getAvgDurationMs() != null ? s.getAvgDurationMs() : 0.0)
                .errorRatePercent(Math.round(errorRate * 100.0) / 100.0)
                .anomaly(s.isAnomaly())
                .recommendation(s.getRecommendation())
                .errorCategorySummary(s.getErrorCategorySummary())
                .build();
    }
}

