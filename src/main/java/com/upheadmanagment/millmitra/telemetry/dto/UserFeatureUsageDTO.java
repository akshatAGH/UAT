/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Data Transfer Object representing per-user feature usage statistics.
 *
 * <p>Returned by the admin telemetry API and maps directly from
 * {@link com.upheadmanagment.millmitra.telemetry.entity.UserFeatureStats}.</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserFeatureUsageDTO {

    /** Authenticated user ID. */
    private Long userId;

    /** Feature identifier (e.g. "SAUDA_CREATE"). */
    private String featureName;

    /** Cumulative number of times this user has used this feature. */
    private long totalUsageCount;

    /** Number of successful calls. */
    private long successCount;

    /** Error rate percentage (0–100). */
    private double errorRatePercent;

    /** Average method execution time in milliseconds. */
    private double avgLatencyMs;

    /** When the user first used this feature. */
    private LocalDateTime firstUsedAt;

    /** When the user most recently used this feature. */
    private LocalDateTime lastUsedAt;

    /**
     * Hour-of-day usage frequency map.
     * Key = hour (0–23), Value = number of invocations in that hour.
     * Example: {@code {9: 12, 10: 8, 14: 20}} → peak usage at 2 PM.
     */
    private Map<Integer, Long> usageByHour;

    /**
     * Peak usage hour (0–23) — the hour with the highest call count.
     * {@code -1} if no data is available.
     */
    private int peakUsageHour;
}

