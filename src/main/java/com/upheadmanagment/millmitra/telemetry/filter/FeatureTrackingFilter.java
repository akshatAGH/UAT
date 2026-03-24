/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.filter;

import com.upheadmanagment.millmitra.telemetry.context.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Servlet filter that initialises the {@link TraceContext} at the very start of
 * each HTTP request and clears it in the {@code finally} block to prevent memory
 * leaks in thread-pool environments.
 *
 * <p>This filter intentionally runs at a <strong>low order</strong> (after Spring Security)
 * so that JWT authentication has already populated the {@code SecurityContext} by the
 * time {@link com.upheadmanagment.millmitra.telemetry.aspect.FeatureUsageAspect} reads it.</p>
 *
 * <p>It also wraps the response with a {@link StatusCapturingResponseWrapper} so the
 * final HTTP status code can be forwarded to {@link com.upheadmanagment.millmitra.telemetry.service.TelemetryService}.</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
public class FeatureTrackingFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Wrap the response to capture the status code after dispatch
        StatusCapturingResponseWrapper wrappedResponse = new StatusCapturingResponseWrapper(response);

        try {
            // Populate context — featureId will be overwritten by the AOP aspect once
            // the @TrackFeature annotation is resolved on the controller method.
            TraceContext.setStartTime(System.currentTimeMillis());
            TraceContext.setRequestUri(request.getRequestURI());
            TraceContext.setHttpMethod(request.getMethod());
            TraceContext.setClientIp(extractClientIp(request)); // NEW

            filterChain.doFilter(request, wrappedResponse);

        } finally {
            // CRITICAL: always clear to prevent ThreadLocal memory leaks
            TraceContext.clear();
        }
    }

    /**
     * Extracts the real client IP, respecting X-Forwarded-For from Nginx / AWS ALB.
     * Falls back to {@code request.getRemoteAddr()} for direct connections.
     */
    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    // ─── Inner wrapper ─────────────────────────────────────────────────────────

    /**
     * Thin wrapper that intercepts {@code setStatus} calls so we can read the
     * final HTTP status code after {@code filterChain.doFilter} returns.
     */
    public static class StatusCapturingResponseWrapper extends HttpServletResponseWrapper {

        private int statusCode = HttpServletResponse.SC_OK;

        public StatusCapturingResponseWrapper(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void setStatus(int sc) {
            this.statusCode = sc;
            super.setStatus(sc);
        }


        @Override
        public void sendError(int sc) throws IOException {
            this.statusCode = sc;
            super.sendError(sc);
        }

        @Override
        public void sendError(int sc, String msg) throws IOException {
            this.statusCode = sc;
            super.sendError(sc, msg);
        }

        public int getCapturedStatus() {
            return statusCode;
        }
    }
}
