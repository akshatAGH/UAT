/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.interceptor;

import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.telemetry.context.TraceContext;
import com.upheadmanagment.millmitra.telemetry.service.TelemetryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Spring MVC interceptor that captures telemetry for errors that occur
 * <strong>before</strong> the controller method body executes.
 *
 * <h3>Problem solved</h3>
 * <p>The {@link com.upheadmanagment.millmitra.telemetry.aspect.FeatureUsageAspect} AOP advice
 * wraps the controller method body. However, if Spring MVC fails <em>before</em> calling the
 * method (e.g. parameter type-conversion failure like
 * {@code "Failed to convert String to LocalDateTime"}), the AOP advice never fires
 * and the error is silently lost from telemetry.</p>
 *
 * <h3>How it works</h3>
 * <ol>
 *   <li>{@code afterCompletion} is called by Spring MVC after every request — even ones
 *       that fail at argument-resolution time.</li>
 *   <li>If {@link TraceContext#isTracked()} is {@code true}, the AOP aspect already handled
 *       it — do nothing (prevents double-counting).</li>
 *   <li>Otherwise, if the handler method has {@code @TrackFeature} and an exception occurred
 *       (or the response status is ≥ 400), record a failure event.</li>
 * </ol>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TelemetryHandlerInterceptor implements HandlerInterceptor {

    private final TelemetryService telemetryService;

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {

        // Only process @TrackFeature-annotated controller methods
        if (!(handler instanceof HandlerMethod handlerMethod)) return;
        TrackFeature annotation = handlerMethod.getMethodAnnotation(TrackFeature.class);
        if (annotation == null) return;

        // If AOP aspect already handled this request — do nothing (no double-counting)
        if (TraceContext.isTracked()) return;

        // Determine if the request was a failure (exception OR 4xx/5xx status)
        boolean isError = (ex != null) || (response.getStatus() >= 400);
        if (!isError) return;

        // ── Record the pre-method failure ─────────────────────────────────────
        String featureId  = annotation.value();
        Long   startTime  = TraceContext.getStartTime();
        long   durationMs = startTime != null ? System.currentTimeMillis() - startTime : 0L;
        String clientIp   = TraceContext.getClientIp();
        Long   userId     = resolveUserId();

        String errorMsg = ex != null
                ? ex.getClass().getSimpleName() + ": " + ex.getMessage()
                : "HTTP " + response.getStatus();

        log.warn("[Telemetry-Interceptor] Pre-method error captured: feature={}, status={}, error={}",
                featureId, response.getStatus(), errorMsg);

        telemetryService.saveLogAsync(
                featureId,
                request.getRequestURI(),
                request.getMethod(),
                false,
                durationMs,
                response.getStatus(),
                errorMsg,
                userId,
                clientIp
        );
    }

    /** Resolve userId from SecurityContext (still available at interceptor level). */
    private Long resolveUserId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated()
                    && auth.getPrincipal() instanceof User user) {
                return user.getId();
            }
        } catch (Exception e) {
            log.debug("[Telemetry-Interceptor] Could not resolve userId: {}", e.getMessage());
        }
        return null;
    }
}

