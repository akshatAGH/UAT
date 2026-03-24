/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.context;

/**
 * Thread-local holder that carries request-scoped telemetry data across the
 * Filter → Aspect → Service pipeline without polluting method signatures.
 *
 * <p><strong>Lifecycle</strong>: Set in {@code FeatureTrackingFilter} at request start;
 * read in {@code FeatureUsageAspect}; always cleared in the filter's {@code finally} block
 * to prevent memory leaks in thread-pool environments.</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
public final class TraceContext {

    private static final ThreadLocal<Long>    START_TIME  = new ThreadLocal<>();
    private static final ThreadLocal<String>  FEATURE_ID  = new ThreadLocal<>();
    private static final ThreadLocal<String>  REQUEST_URI = new ThreadLocal<>();
    private static final ThreadLocal<String>  HTTP_METHOD = new ThreadLocal<>();
    private static final ThreadLocal<String>  CLIENT_IP   = new ThreadLocal<>();
    /** Set to true by the AOP aspect after it handles a request — prevents interceptor double-counting. */
    private static final ThreadLocal<Boolean> TRACKED     = new ThreadLocal<>();

    private TraceContext() {
        // Utility class — no instantiation
    }

    // ─── Start Time ────────────────────────────────────────────────────────────

    public static void setStartTime(long startTime) {
        START_TIME.set(startTime);
    }

    public static Long getStartTime() {
        return START_TIME.get();
    }

    // ─── Feature ID ────────────────────────────────────────────────────────────

    public static void setFeatureId(String featureId) {
        FEATURE_ID.set(featureId);
    }

    public static String getFeatureId() {
        return FEATURE_ID.get();
    }

    // ─── Request URI ───────────────────────────────────────────────────────────

    public static void setRequestUri(String uri) {
        REQUEST_URI.set(uri);
    }

    public static String getRequestUri() {
        return REQUEST_URI.get();
    }

    // ─── HTTP Method ───────────────────────────────────────────────────────────

    public static void setHttpMethod(String method) {
        HTTP_METHOD.set(method);
    }

    public static String getHttpMethod() {
        return HTTP_METHOD.get();
    }

    // NEW ─────────────────────────────────────────────────────────────────────
    public static void setClientIp(String ip) {
        CLIENT_IP.set(ip);
    }

    public static String getClientIp() {
        return CLIENT_IP.get();
    }

    /** Called by FeatureUsageAspect after it records a telemetry event. */
    public static void markTracked()   { TRACKED.set(true); }
    /** Returns true if the AOP aspect already recorded telemetry for this request. */
    public static boolean isTracked()  { return Boolean.TRUE.equals(TRACKED.get()); }

    // ─── Lifecycle ─────────────────────────────────────────────────────────────

    /**
     * Must be called at the end of every request (in a finally block) to
     * prevent {@link ThreadLocal} memory leaks in container thread pools.
     */
    public static void clear() {
        START_TIME.remove();
        FEATURE_ID.remove();
        REQUEST_URI.remove();
        HTTP_METHOD.remove();
        CLIENT_IP.remove();
        TRACKED.remove();
    }
}
