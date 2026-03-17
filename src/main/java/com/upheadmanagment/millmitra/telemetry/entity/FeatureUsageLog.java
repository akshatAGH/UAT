/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * JPA entity that stores a single raw telemetry event for every tracked API call.
 *
 * <p>Records are retained for <strong>30 days</strong> and then archived/deleted by
 * a scheduled cleanup job. Long-term analytics rely on {@link DailyFeatureSummary}.</p>
 *
 * <p><strong>Table</strong>: {@code feature_usage_logs}</p>
 *
 * @author Uphead Management
 * @since 1.0
 */
@Entity
@Table(
    name = "feature_usage_logs",
    indexes = {
        @Index(name = "idx_ful_feature_id",  columnList = "feature_id"),
        @Index(name = "idx_ful_user_id",     columnList = "user_id"),
        @Index(name = "idx_ful_timestamp",   columnList = "timestamp"),
        @Index(name = "idx_ful_feat_ts",     columnList = "feature_id, timestamp")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeatureUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifier supplied via {@code @TrackFeature("FEATURE_ID")}. */
    @Column(name = "feature_id", nullable = false, length = 100)
    private String featureId;

    /** Authenticated user id (null for anonymous/public endpoints). */
    @Column(name = "user_id")
    private Long userId;

    /** Full request URI (e.g. {@code /api/v1/mill-mitra/sauda/create}). */
    @Column(name = "endpoint", length = 512)
    private String endpoint;

    /** HTTP verb: GET, POST, PUT, PATCH, DELETE, etc. */
    @Column(name = "http_method", length = 10)
    private String httpMethod;

    /** {@code true} if the response status code is 2xx. */
    @Column(name = "is_success", nullable = false)
    private boolean success;

    /** Wall-clock execution time of the annotated method in milliseconds. */
    @Column(name = "duration_ms")
    private Long durationMs;

    /** HTTP response status code (200, 400, 500 …). */
    @Column(name = "status_code")
    private Integer statusCode;

    /**
     * Short, PII-free summary of any exception that was thrown.
     * Sensitive data (tokens, passwords, emails) must NOT be stored here.
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "timestamp", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime timestamp;

    /**
     * Client IP address — populated for every request (authenticated + anonymous).
     * For anonymous users this is the only caller identifier available.
     * Respects X-Forwarded-For so reverse-proxy deployments work correctly.
     */
    @Column(name = "client_ip", length = 50)
    private String clientIp;
}
