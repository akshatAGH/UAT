/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.aspect;

import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.telemetry.context.TraceContext;
import com.upheadmanagment.millmitra.telemetry.service.TelemetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * AOP aspect that intercepts every method annotated with {@link TrackFeature}.
 *
 * <p><strong>Fix for userId = null</strong>: The userId is resolved HERE on the
 * main request thread where {@code SecurityContextHolder} is populated.
 * It is then passed explicitly to {@link TelemetryService#saveLogAsync} so the
 * async thread never needs to touch the {@code SecurityContext}.</p>
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class FeatureUsageAspect {

    private final TelemetryService telemetryService;

    /**
     * Around advice that wraps any method annotated with {@code @TrackFeature}.
     *
     * @param joinPoint    the intercepted join point
     * @param trackFeature the annotation instance (provides the feature identifier)
     * @return whatever the intercepted method returns
     * @throws Throwable re-throws any exception from the intercepted method
     */
    @Around("@annotation(trackFeature)")
    public Object trackFeatureUsage(ProceedingJoinPoint joinPoint, TrackFeature trackFeature) throws Throwable {
        String featureId  = trackFeature.value();
        TraceContext.setFeatureId(featureId);

        long   startTime  = TraceContext.getStartTime() != null
                            ? TraceContext.getStartTime()
                            : System.currentTimeMillis();
        String endpoint   = TraceContext.getRequestUri();
        String httpMethod = TraceContext.getHttpMethod();
        String clientIp   = TraceContext.getClientIp();

        // ── Resolve userId on the MAIN request thread ────────────────────────
        // SecurityContextHolder is ThreadLocal — it is EMPTY inside @Async threads.
        Long userId = resolveUserIdOnMainThread();

        boolean success      = true;
        String  errorMessage = null;

        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            success      = false;
            errorMessage = ex.getClass().getSimpleName() + ": " + ex.getMessage();
            throw ex;
        } finally {
            long durationMs = System.currentTimeMillis() - startTime;
            log.debug("[Telemetry] feature={}, user={}, ip={}, duration={}ms, success={}",
                      featureId, userId, clientIp, durationMs, success);

            // Mark BEFORE async dispatch so the interceptor's afterCompletion sees it
            TraceContext.markTracked();

            telemetryService.saveLogAsync(
                    featureId, endpoint, httpMethod,
                    success, durationMs, null, errorMessage,
                    userId, clientIp);
        }
    }

    /** Runs on the main request thread where SecurityContext is available. */
    private Long resolveUserIdOnMainThread() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()
                    && auth.getPrincipal() instanceof User user) {
                return user.getId();
            }
        } catch (Exception ex) {
            log.warn("[Telemetry] Could not resolve userId: {}", ex.getMessage());
        }
        return null;
    }
}
