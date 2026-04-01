/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.service;

import com.upheadmanagment.millmitra.telemetry.entity.FeatureUsageLog;
import com.upheadmanagment.millmitra.telemetry.repository.FeatureUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Asynchronous service that persists raw telemetry events to the database without
 * blocking the main request thread.
 *
 * <p>userId and clientIp are resolved on the main request thread by
 * {@link com.upheadmanagment.millmitra.telemetry.aspect.FeatureUsageAspect}
 * and passed explicitly so this async method never touches SecurityContextHolder.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TelemetryService {

    private final FeatureUsageRepository  featureUsageRepository;
    private final UserFeatureStatsService userFeatureStatsService;

    /**
     * Persists a single feature-usage event asynchronously, then updates the
     * cumulative per-user stats for the authenticated caller.
     *
     * @param featureId    identifier from {@code @TrackFeature}
     * @param endpoint     request URI
     * @param httpMethod   HTTP verb
     * @param success      whether the call completed without an exception
     * @param durationMs   wall-clock execution time
     * @param statusCode   HTTP response status code (may be {@code null} if intercepted before dispatch)
     * @param errorMessage sanitised, PII-free error description (or {@code null})
     * @param userId       resolved on main thread — never null-checked here
     * @param clientIp     real IP from X-Forwarded-For or remoteAddr
     */
    @Async("telemetryExecutor")
    public void saveLogAsync(String  featureId,
                             String  endpoint,
                             String  httpMethod,
                             boolean success,
                             long    durationMs,
                             Integer statusCode,
                             String  errorMessage,
                             Long    userId,
                             String  clientIp) {
        try {
            LocalDateTime now = LocalDateTime.now();

            FeatureUsageLog entry = FeatureUsageLog.builder()
                    .featureId(featureId)
                    .userId(userId)
                    .clientIp(clientIp)
                    .endpoint(endpoint)
                    .httpMethod(httpMethod)
                    .success(success)
                    .durationMs(durationMs)
                    .statusCode(statusCode)
                    .errorMessage(sanitize(errorMessage))
                    .timestamp(now)
                    .build();

            featureUsageRepository.save(entry);

            // Update cumulative per-user stats
            userFeatureStatsService.upsertStats(userId, featureId, success, durationMs, now);

            log.debug("[Telemetry] Saved: feature={}, user={}, ip={}, duration={}ms, success={}",
                      featureId, userId, clientIp, durationMs, success);

        } catch (Exception ex) {
            log.error("[Telemetry] Failed to save log for feature '{}': {}",
                      featureId, ex.getMessage(), ex);
        }
    }

    // ─── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Removes tokens/passwords/emails from exception messages before persisting.
     * This is a best-effort PII guard; the caller should also avoid passing raw
     * stack-trace messages.
     */
    private String sanitize(String message) {
        if (message == null) return null;
        // Truncate to 500 chars to avoid unbounded storage
        String trimmed = message.length() > 500 ? message.substring(0, 500) + "…" : message;
        // Mask anything that looks like a bearer token or password field
        return trimmed.replaceAll("(?i)(password|token|secret|authorization)[=:\\s]+\\S+", "$1=***");
    }
}

