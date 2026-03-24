/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.entity;

import com.upheadmanagment.millmitra.serializer.MapSerializerIntegerAndLong;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * JPA entity that stores <strong>cumulative</strong>, per-user feature usage statistics.
 *
 * <p>One row exists per {@code (userId, featureId)} pair. The row is upserted every time
 * a {@code @TrackFeature}-annotated endpoint is invoked. This gives product/ops teams
 * instant answers to questions like:</p>
 * <ul>
 *   <li>"How many times has user 42 used SAUDA_CREATE?"</li>
 *   <li>"When did user 42 last use the QC module?"</li>
 *   <li>"What hours of the day does user 42 typically use the app?"</li>
 * </ul>
 *
 * <p><strong>Table</strong>: {@code user_feature_stats}</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Entity
@Table(
    name = "user_feature_stats",
    uniqueConstraints = {
        @UniqueConstraint(name = "uq_ufs_user_feature", columnNames = {"user_id", "feature_id"})
    },
    indexes = {
        @Index(name = "idx_ufs_user_id",  columnList = "user_id"),
        @Index(name = "idx_ufs_feature",  columnList = "feature_id"),
        @Index(name = "idx_ufs_last_used",columnList = "last_used_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserFeatureStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The authenticated user who triggered the feature. */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Feature identifier matching {@code @TrackFeature("FEATURE_ID")}. */
    @Column(name = "feature_id", nullable = false, length = 100)
    private String featureId;

    /** Running total of all invocations by this user for this feature. */
    @Column(name = "total_usage_count", nullable = false)
    @Builder.Default
    private long totalUsageCount = 0L;

    /** Number of successful invocations by this user. */
    @Column(name = "success_count", nullable = false)
    @Builder.Default
    private long successCount = 0L;

    /** Running average execution time in milliseconds (Welford's online algorithm). */
    @Column(name = "avg_duration_ms")
    private Double avgDurationMs;

    /** Timestamp of the very first use (never updated after initial insert). */
    @Column(name = "first_used_at", updatable = false)
    private LocalDateTime firstUsedAt;

    /** Timestamp of the most recent use — updated on every invocation. */
    @Column(name = "last_used_at")
    @UpdateTimestamp
    private LocalDateTime lastUsedAt;

    /**
     * Hour-of-day frequency map: key = 0–23 (hour), value = number of calls in that hour.
     * Stored as JSON (e.g. {@code {"9":12,"10":8,"14":20}}).
     * Reveals the user's typical active periods.
     */
    @Column(name = "usage_by_hour", columnDefinition = "TEXT")
    @Convert(converter = MapSerializerIntegerAndLong.class)
    @Builder.Default
    private Map<Integer, Long> usageByHour = new HashMap<>();

    // ─── Derived / helper fields ───────────────────────────────────────────────

    /** Error rate as a fraction: {@code (total - success) / total}. */
    @Column(name = "error_rate")
    private Double errorRate;
}

