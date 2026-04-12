/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.dto.request_response.dashboard;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record.AverageValues;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Dashboard response model for the LAB_TECHNICIAN role.
 * <p>
 * Provides a single-screen snapshot of today's inbound QC work:
 * <ul>
 *   <li>Truck counts broken down by QC lifecycle status</li>
 *   <li>Quick aggregate counts (pending / in-progress / completed)</li>
 *   <li>Average QC parameter readings across all reports for today</li>
 *   <li>Count of trucks that carry at least one quality claim</li>
 *   <li>List of trucks still waiting for QC to begin</li>
 * </ul>
 *
 * @author SUNIT MAL
 * @since 12-04-26
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LabTechnicianDashboardResponse {


    // ── Aggregate counts ────────────────────────────────────────────────────

    /** Trucks awaiting QC (statuses: {@code OPEN}, {@code QC_NOT_STARTED}). */
    private long pendingQcCount;

    /**
     * Trucks with QC in progress ({@code QC_STARTED}, {@code QC_INITIAL_COMPLETE},
     * and {@code QC_INTERMEDIATE_COMPLETE} when final-QC is enabled).
     */
    private long inProgressQcCount;

    /**
     * Trucks whose QC is done for the day.
     * Includes {@code QC_INTERMEDIATE_COMPLETE} when final-QC is disabled (it is the terminal step).
     */
    private long completedQcCount;

    /** Sum of all inbound trucks registered today (pendingQcCount + inProgressQcCount + completedQcCount). */
    private long totalTrucksToday;

    /** Trucks that have at least one quality claim raised against them today. */
    private long trucksWithClaimsCount;

    // ── Per-status breakdown ─────────────────────────────────────────────────

    /**
     * Fine-grained count keyed by each {@link SaudaStatus} name.
     * Keys match the enum constants, e.g. {@code "QC_NOT_STARTED"}, {@code "QC_STARTED"}, …
     */
    private Map<String, Long> qcStatusCounts;

    // ── QC parameter averages ────────────────────────────────────────────────

    /**
     * Averaged quality-check readings (moisture, gluten, refraction, hectorLiter,
     * sedimentationValue) across all QC reports created today for the selected mill.
     * All fields are {@code 0} when no reports exist yet.
     */
    private AverageValues todayQcAverages;

    // ── Pending truck list ───────────────────────────────────────────────────

    /**
     * Compact summary of each truck that is still waiting for QC ({@code QC_NOT_STARTED}).
     * Ordered by arrival date ascending so the oldest trucks appear first.
     */
    private List<PendingTruckSummary> pendingTrucks;

    // ── Nested record ────────────────────────────────────────────────────────

    /**
     * Lightweight snapshot of a single inbound record that has not started QC yet.
     *
     * @param inboundId   {@link com.upheadmanagment.millmitra.entity.inward.InboundDetails#getId()}
     * @param shipmentId  Associated shipment ID (may be {@code null})
     * @param truckNumber Truck registration number from the linked shipment
     * @param supplier    Supplier / party name from the linked shipment
     * @param saudaStatus Current QC lifecycle status
     * @param arrivedAt   Truck arrival date/time (from shipment) or inbound record creation time
     */
    public record PendingTruckSummary(
            Long inboundId,
            Long shipmentId,
            String truckNumber,
            String supplier,
            SaudaStatus saudaStatus,
            @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS", timezone = "Asia/Kolkata")
            LocalDateTime arrivedAt
    ) {
    }
}

