/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * JPQL constructor-expression projection for real-time feature aggregation
 * from {@code feature_usage_logs} grouped by (userId, featureId).
 *
 * @author Uphead Management
 * @since 1.0
 */
@Getter
@AllArgsConstructor
public class FeatureAggRow {
    private final Long          userId;
    private final String        featureId;
    private final long          totalCount;
    private final long          successCount;
    private final Double        avgDurationMs;
    /** Timestamp of the first call in the requested window. */
    private final LocalDateTime firstUsedAt;
    /** Timestamp of the last call in the requested window. */
    private final LocalDateTime lastUsedAt;
    /** Most recent client IP recorded for this user+feature in the window. */
    private final String        clientIp;
}
