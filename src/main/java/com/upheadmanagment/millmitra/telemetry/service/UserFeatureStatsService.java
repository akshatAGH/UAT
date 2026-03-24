/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.service;

import com.upheadmanagment.millmitra.telemetry.dto.UserFeatureUsageDTO;
import com.upheadmanagment.millmitra.telemetry.entity.UserFeatureStats;
import com.upheadmanagment.millmitra.telemetry.repository.UserFeatureStatsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages cumulative per-user, per-feature usage statistics.
 *
 * <h3>Key operations</h3>
 * <ul>
 *   <li>{@link #upsertStats} — called asynchronously by {@link TelemetryService} after
 *       every tracked API call. Performs an atomic read-modify-write on the
 *       {@code user_feature_stats} row for the given {@code (userId, featureId)} pair.</li>
 *   <li>{@link #getUserStats} / {@link #getFeatureTopUsers} — query helpers used by the
 *       admin REST API.</li>
 * </ul>
 *
 * <h3>Incremental average (Welford's online algorithm)</h3>
 * <p>The average duration is updated incrementally with each call to avoid reloading all
 * historical raw logs:</p>
 * <pre>
 *   newAvg = oldAvg + (newValue - oldAvg) / newCount
 * </pre>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserFeatureStatsService {

    private final UserFeatureStatsRepository userFeatureStatsRepository;

    // ════════════════════════════════════════════════════════════════���══════════
    // UPSERT — called per invocation
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Atomically upserts the cumulative stats for the given {@code (userId, featureId)} pair.
     *
     * <p>This method is {@code @Transactional} to prevent lost-update anomalies when
     * concurrent requests arrive for the same user+feature.</p>
     *
     * @param userId     authenticated user's id (ignored / no-op if {@code null})
     * @param featureId  feature identifier from {@code @TrackFeature}
     * @param success    whether the call completed without an exception
     * @param durationMs wall-clock execution time in milliseconds
     * @param usedAt     exact timestamp of the invocation
     */
    @Transactional
    public void upsertStats(Long userId, String featureId,
                            boolean success, long durationMs,
                            LocalDateTime usedAt) {
        if (userId == null) return;  // anonymous / unauthenticated — skip

        try {
            UserFeatureStats stats = userFeatureStatsRepository
                    .findByUserIdAndFeatureId(userId, featureId)
                    .orElseGet(() -> UserFeatureStats.builder()
                            .userId(userId)
                            .featureId(featureId)
                            .firstUsedAt(usedAt)
                            .usageByHour(new HashMap<>())
                            .build());

            long newCount = stats.getTotalUsageCount() + 1;
            long newSuccess = stats.getSuccessCount() + (success ? 1 : 0);

            // Welford's incremental average
            double oldAvg = stats.getAvgDurationMs() != null ? stats.getAvgDurationMs() : 0.0;
            double newAvg = oldAvg + ((double) durationMs - oldAvg) / newCount;

            // Hour-of-day frequency
            int hour = usedAt.getHour();
            Map<Integer, Long> byHour = stats.getUsageByHour() != null
                    ? new HashMap<>(stats.getUsageByHour())
                    : new HashMap<>();
            byHour.merge(hour, 1L, Long::sum);

            // Error rate
            double errorRate = newCount > 0 ? (double)(newCount - newSuccess) / newCount : 0.0;

            stats.setTotalUsageCount(newCount);
            stats.setSuccessCount(newSuccess);
            stats.setAvgDurationMs(newAvg);
            stats.setLastUsedAt(usedAt);
            stats.setUsageByHour(byHour);
            stats.setErrorRate(errorRate);

            userFeatureStatsRepository.save(stats);

        } catch (Exception ex) {
            log.error("[UserStats] Failed to upsert stats for user={} feature={}: {}",
                    userId, featureId, ex.getMessage(), ex);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // QUERY HELPERS
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Returns all features used by a user, ordered by total usage count descending.
     */
    @Transactional(readOnly = true)
    public List<UserFeatureUsageDTO> getUserStats(Long userId) {
        return userFeatureStatsRepository
                .findAllByUserIdOrderByUsage(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Returns the most recently used features by a user, ordered by {@code lastUsedAt} descending.
     */
    @Transactional(readOnly = true)
    public List<UserFeatureUsageDTO> getRecentActivityByUser(Long userId) {
        return userFeatureStatsRepository
                .findRecentByUserId(userId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Returns all users who used a feature, ordered by total usage count descending.
     */
    @Transactional(readOnly = true)
    public List<UserFeatureUsageDTO> getFeatureTopUsers(String featureId, int topN) {
        return userFeatureStatsRepository
                .findTopUsersByFeature(featureId, topN)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    /**
     * Returns the full stats for a single user+feature combination.
     */
    @Transactional(readOnly = true)
    public UserFeatureUsageDTO getSingleUserFeatureStat(Long userId, String featureId) {
        return userFeatureStatsRepository
                .findByUserIdAndFeatureId(userId, featureId)
                .map(this::toDTO)
                .orElse(null);
    }

    // ═══════════════════════════════════════════════════════════════════════════
    // MAPPING
    // ═══════════════════════════════════════════════════════════════════════════

    private UserFeatureUsageDTO toDTO(UserFeatureStats s) {
        double errorRatePercent = s.getErrorRate() != null
                ? Math.round(s.getErrorRate() * 10_000.0) / 100.0
                : 0.0;

        int peakHour = -1;
        if (s.getUsageByHour() != null && !s.getUsageByHour().isEmpty()) {
            peakHour = s.getUsageByHour().entrySet().stream()
                    .max(Comparator.comparingLong(Map.Entry::getValue))
                    .map(Map.Entry::getKey)
                    .orElse(-1);
        }

        return UserFeatureUsageDTO.builder()
                .userId(s.getUserId())
                .featureName(s.getFeatureId())
                .totalUsageCount(s.getTotalUsageCount())
                .successCount(s.getSuccessCount())
                .errorRatePercent(errorRatePercent)
                .avgLatencyMs(s.getAvgDurationMs() != null ? s.getAvgDurationMs() : 0.0)
                .firstUsedAt(s.getFirstUsedAt())
                .lastUsedAt(s.getLastUsedAt())
                .usageByHour(s.getUsageByHour())
                .peakUsageHour(peakHour)
                .build();
    }
}

