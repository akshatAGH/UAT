/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Central alerting hub for the telemetry anomaly-detection pipeline.
 *
 * <p>Currently dispatches alerts as structured {@code WARN}-level log entries.
 * The class is designed for extension — simply inject an {@code EmailService} or
 * HTTP client to forward alerts to Slack/PagerDuty/Firebase without changing callers.</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Slf4j
@Service
public class AlertService {

    /**
     * Fires an alert for the given feature anomaly.
     *
     * @param featureId       the feature whose metrics breached the threshold
     * @param date            the affected date
     * @param durationAnomaly {@code true} if avg-duration breached 2σ
     * @param errorRateAnomaly {@code true} if error-rate breached 2σ
     * @param recommendation  the auto-generated recommendation
     */
    public void triggerAlert(String featureId,
                             LocalDate date,
                             boolean durationAnomaly,
                             boolean errorRateAnomaly,
                             String recommendation) {

        String metrics = buildMetricDescription(durationAnomaly, errorRateAnomaly);

        log.warn("""
                ╔══════════════════════════════════════════════════╗
                ║            TELEMETRY ANOMALY ALERT               ║
                ╠══════════════════════════════════════════════════╣
                ║  Feature   : {}
                ║  Date      : {}
                ║  Metrics   : {}
                ║  Action    : {}
                ╚══════════════════════════════════════════════════╝
                """,
                featureId, date, metrics, recommendation);

        // ─── Extension Points ─────────────────────────────────────────────────
        // sendEmailAlert(featureId, date, metrics, recommendation);
        // sendSlackNotification(featureId, date, metrics, recommendation);
        // sendFirebasePushNotification(featureId, date, metrics, recommendation);
    }

    private String buildMetricDescription(boolean durationAnomaly, boolean errorRateAnomaly) {
        if (durationAnomaly && errorRateAnomaly) return "HIGH_LATENCY + HIGH_ERROR_RATE";
        if (durationAnomaly)                      return "HIGH_LATENCY";
        if (errorRateAnomaly)                     return "HIGH_ERROR_RATE";
        return "UNKNOWN";
    }
}

