/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.dashboard;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.LabTechnicianDashboardResponse;
import com.upheadmanagment.millmitra.dto.request_response.dashboard.purchase.record.AverageValues;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.inward.QualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service layer for the Lab Technician Dashboard.
 * <p>
 * Aggregates inbound QC data for a specific mill and date into a single response object:
 * <ul>
 *   <li>Truck counts by QC lifecycle status (pending / in-progress / completed)</li>
 *   <li>Averaged QC parameter readings (moisture, gluten, refraction, …)</li>
 *   <li>Number of trucks with active quality claims</li>
 *   <li>List of trucks still waiting for QC (quick-action list)</li>
 * </ul>
 *
 * @author SUNIT MAL
 * @since 12-04-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LabTechnicianDashboardService {

    private final InboundDetailsRepo inboundDetailsRepo;
    private final ShipmentRepo shipmentRepo;
    private final QualityCheckReportRepo qualityCheckReportRepo;
    private final UserAuthProvider userAuthProvider;
    private final ObjectMapper objectMapper;
    private final FeatureSource featureSource;

    // ── Feature key ──────────────────────────────────────────────────────────

    private static final String FEATURE_USE_FINAL_QC = "feature.qc.use_final_qc";

    // ── Static status groups (never change) ──────────────────────────────────

    private static final List<String> PENDING_STATUSES = List.of(
            SaudaStatus.OPEN.name(),
            SaudaStatus.QC_NOT_STARTED.name()
    );

    /**
     * In-progress statuses when {@code feature.qc.use_final_qc=true}.
     * Includes {@code QC_INTERMEDIATE_COMPLETE} because a final QC step is still required.
     */
    private static final List<String> IN_PROGRESS_STATUSES_FINAL_QC_ON = List.of(
            SaudaStatus.QC_STARTED.name(),
            SaudaStatus.QC_INITIAL_COMPLETE.name(),
            SaudaStatus.QC_INTERMEDIATE_COMPLETE.name()
    );

    /**
     * In-progress statuses when {@code feature.qc.use_final_qc=false}.
     * {@code QC_INTERMEDIATE_COMPLETE} is the terminal QC step so it is excluded here
     * and moved to the completed group.
     */
    private static final List<String> IN_PROGRESS_STATUSES_FINAL_QC_OFF = List.of(
            SaudaStatus.QC_STARTED.name(),
            SaudaStatus.QC_INITIAL_COMPLETE.name()
    );

    /**
     * Completed statuses when {@code feature.qc.use_final_qc=true}.
     * {@code QC_FINAL_COMPLETE} is the explicit terminal QC status in this mode.
     */
    private static final List<String> COMPLETED_STATUSES_FINAL_QC_ON = List.of(
            SaudaStatus.QC_FINAL_COMPLETE.name(),
            SaudaStatus.UNLOADING_COMPLETE.name(),
            SaudaStatus.PAYMENT_COMPLETED.name()
    );

    /**
     * Completed statuses when {@code feature.qc.use_final_qc=false}.
     * {@code QC_INTERMEDIATE_COMPLETE} is the terminal QC step and therefore counted as done.
     */
    private static final List<String> COMPLETED_STATUSES_FINAL_QC_OFF = List.of(
            SaudaStatus.QC_INTERMEDIATE_COMPLETE.name(),
            SaudaStatus.QC_FINAL_COMPLETE.name(),
            SaudaStatus.UNLOADING_COMPLETE.name(),
            SaudaStatus.PAYMENT_COMPLETED.name()
    );

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Builds the Lab Technician Dashboard for the given mill and date.
     *
     * <p>When {@code millId} is {@code null}, the mills visible to the currently
     * authenticated user (from {@link UserAuthProvider}) are used instead.
     *
     * <p>Status groupings are resolved at runtime from the
     * {@code feature.qc.use_final_qc} flag so the dashboard correctly reflects
     * whether a dedicated final-QC step is part of the workflow:
     * <ul>
     *   <li>{@code false} (default) – {@code QC_INTERMEDIATE_COMPLETE} is the
     *       terminal QC status and is counted as <em>completed</em>.</li>
     *   <li>{@code true} – {@code QC_INTERMEDIATE_COMPLETE} is still
     *       <em>in-progress</em>; {@code QC_FINAL_COMPLETE} is the terminal step.</li>
     * </ul>
     *
     * @param millId      optional mill filter; when absent the user's own mills are used
     * @param requestDate the date whose data should be returned
     * @return fully populated {@link LabTechnicianDashboardResponse}
     */
    public LabTechnicianDashboardResponse getDashboard(Long millId, LocalDateTime requestDate) {

        // ── Feature flag ─────────────────────────────────────────────────────
        boolean finalQcEnabled = featureSource.isEnabled(FEATURE_USE_FINAL_QC);
        List<String> inProgressStatuses = finalQcEnabled ? IN_PROGRESS_STATUSES_FINAL_QC_ON  : IN_PROGRESS_STATUSES_FINAL_QC_OFF;
        List<String> completedStatuses  = finalQcEnabled ? COMPLETED_STATUSES_FINAL_QC_ON    : COMPLETED_STATUSES_FINAL_QC_OFF;

        // ── Date window ──────────────────────────────────────────────────────
        LocalDateTime start = requestDate.toLocalDate().atStartOfDay();
        LocalDateTime end   = requestDate.toLocalDate().atTime(LocalTime.MAX);

        // ── Mill IDs to JSON ─────────────────────────────────────────────────
        List<Long> millIds = millId != null
                ? List.of(millId)
                : Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());

        String millJson;
        try {
            millJson = objectMapper.writeValueAsString(millIds);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize millIds to JSON; defaulting to empty array: {}", e.getMessage());
            millJson = "[]";
        }

        // ── Fetch by status groups (parallel-safe; Spring repos are thread-safe) ──
        List<InboundDetails> pendingList = inboundDetailsRepo
                .findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(PENDING_STATUSES, start, end, millJson);

        List<InboundDetails> inProgressList = inboundDetailsRepo
                .findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(inProgressStatuses, start, end, millJson);

        List<InboundDetails> completedList = inboundDetailsRepo
                .findAllBySaudaStatusesAndCreatedAtBetweenAndMillIdsWithin(completedStatuses, start, end, millJson);

        // ── Trucks with at least one claim ───────────────────────────────────
        List<InboundDetails> withClaims = inboundDetailsRepo
                .findAllByTotalClaimCountGreaterThanAndCreatedAtBetweenAndDeletedFalseAndMillIdsWithin(
                        0, start, end, millJson);

        // ── Per-status count map ─────────────────────────────────────────────
        Map<String, Long> qcStatusCounts = buildStatusCountMap(finalQcEnabled, pendingList, inProgressList, completedList);

        // ── Pending truck detail list ────────────────────────────────────────
        // Only QC_NOT_STARTED trucks go into the actionable pending list
        List<InboundDetails> qcNotStarted = pendingList.stream()
                .filter(d -> d.getSaudaStatus() == SaudaStatus.QC_NOT_STARTED)
                .toList();

        List<Long> shipmentIds = qcNotStarted.stream()
                .map(InboundDetails::getShipmentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, Shipment> shipmentMap = shipmentIds.isEmpty()
                ? Map.of()
                : shipmentRepo.findAllById(shipmentIds).stream()
                        .collect(Collectors.toMap(Shipment::getId, s -> s));

        List<LabTechnicianDashboardResponse.PendingTruckSummary> pendingTrucks = qcNotStarted.stream()
                .sorted(Comparator.comparing(
                        d -> {
                            Shipment s = d.getShipmentId() != null ? shipmentMap.get(d.getShipmentId()) : null;
                            return s != null && s.getArrivalDate() != null ? s.getArrivalDate() : d.getCreatedAt();
                        }
                ))
                .map(d -> {
                    Shipment shipment = d.getShipmentId() != null ? shipmentMap.get(d.getShipmentId()) : null;
                    return new LabTechnicianDashboardResponse.PendingTruckSummary(
                            d.getId(),
                            d.getShipmentId(),
                            shipment != null ? Objects.requireNonNullElse(shipment.getTruckNumber(), "--") : "--",
                            shipment != null ? Objects.requireNonNullElse(shipment.getSupplier(), "--") : "--",
                            d.getSaudaStatus(),
                            shipment != null && shipment.getArrivalDate() != null
                                    ? shipment.getArrivalDate()
                                    : d.getCreatedAt()
                    );
                })
                .toList();

        // ── Average QC readings for today ────────────────────────────────────
        List<Object[]> qcRows = qualityCheckReportRepo.findAllByCreatedAtBetweenNative(start, end, millJson);
        AverageValues todayQcAverages = buildAverageQcValues(qcRows);

        // ── Assemble response ────────────────────────────────────────────────
        long pendingCount    = pendingList.size();
        long inProgressCount = inProgressList.size();
        long completedCount  = completedList.size();

        return LabTechnicianDashboardResponse.builder()
                .pendingQcCount(pendingCount)
                .inProgressQcCount(inProgressCount)
                .completedQcCount(completedCount)
                .totalTrucksToday(pendingCount + inProgressCount + completedCount)
                .trucksWithClaimsCount(withClaims.size())
                .qcStatusCounts(qcStatusCounts)
                .todayQcAverages(todayQcAverages)
                .pendingTrucks(pendingTrucks)
                .build();
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    /**
     * Builds a fine-grained count for every QC-related {@link SaudaStatus} value.
     *
     * <p>The bucket that {@code QC_INTERMEDIATE_COMPLETE} contributes to depends on
     * {@code finalQcEnabled}:
     * <ul>
     *   <li>{@code true}  → in-progress (a final QC step is still required)</li>
     *   <li>{@code false} → completed (intermediate IS the last QC step)</li>
     * </ul>
     */
    private Map<String, Long> buildStatusCountMap(
            boolean finalQcEnabled,
            List<InboundDetails> pending,
            List<InboundDetails> inProgress,
            List<InboundDetails> completed) {

        Map<String, Long> map = new LinkedHashMap<>();
        // Pending group
        map.put(SaudaStatus.OPEN.name(),
                pending.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.OPEN).count());
        map.put(SaudaStatus.QC_NOT_STARTED.name(),
                pending.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_NOT_STARTED).count());
        // In-progress group
        map.put(SaudaStatus.QC_STARTED.name(),
                inProgress.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_STARTED).count());
        map.put(SaudaStatus.QC_INITIAL_COMPLETE.name(),
                inProgress.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_INITIAL_COMPLETE).count());

        // QC_INTERMEDIATE_COMPLETE: bucket depends on feature flag
        if (finalQcEnabled) {
            // Still in-progress — the data is in the inProgress list
            map.put(SaudaStatus.QC_INTERMEDIATE_COMPLETE.name(),
                    inProgress.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_INTERMEDIATE_COMPLETE).count());
        } else {
            // Terminal QC step — the data is in the completed list
            map.put(SaudaStatus.QC_INTERMEDIATE_COMPLETE.name(),
                    completed.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_INTERMEDIATE_COMPLETE).count());
        }

        // Completed group — QC_FINAL_COMPLETE is only included when final-QC is part of the workflow
        if (finalQcEnabled) {
            map.put(SaudaStatus.QC_FINAL_COMPLETE.name(),
                    completed.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.QC_FINAL_COMPLETE).count());
        }
        map.put(SaudaStatus.UNLOADING_COMPLETE.name(),
                completed.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.UNLOADING_COMPLETE).count());
        map.put(SaudaStatus.PAYMENT_COMPLETED.name(),
                completed.stream().filter(d -> d.getSaudaStatus() == SaudaStatus.PAYMENT_COMPLETED).count());
        return Collections.unmodifiableMap(map);
    }

    /**
     * Calculates averaged QC parameters from the native query result rows.
     *
     * <p>Expected column order from
     * {@link QualityCheckReportRepo#findAllByCreatedAtBetweenNative}:
     * {@code stateId [0], moisture [1], gluten [2], hectorLiter [3], sedimentationValue [4], refraction [5]}
     *
     * @param rows raw result rows; each row is an {@code Object[6]}
     * @return averaged values, all zero when {@code rows} is empty
     */
    private AverageValues buildAverageQcValues(List<Object[]> rows) {
        if (rows == null || rows.isEmpty()) {
            return new AverageValues(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        BigDecimal totalMoisture     = BigDecimal.ZERO;
        BigDecimal totalGluten       = BigDecimal.ZERO;
        BigDecimal totalHectorLiter  = BigDecimal.ZERO;
        BigDecimal totalSedimentation = BigDecimal.ZERO;
        BigDecimal totalRefraction   = BigDecimal.ZERO;

        for (Object[] row : rows) {
            totalMoisture      = totalMoisture.add(toBD(row[1]));
            totalGluten        = totalGluten.add(toBD(row[2]));
            totalHectorLiter   = totalHectorLiter.add(toBD(row[3]));
            totalSedimentation = totalSedimentation.add(toBD(row[4]));
            totalRefraction    = totalRefraction.add(toBD(row[5]));
        }

        BigDecimal divisor = BigDecimal.valueOf(rows.size());
        return new AverageValues(
                totalMoisture.divide(divisor, 3, RoundingMode.HALF_UP),
                totalGluten.divide(divisor, 3, RoundingMode.HALF_UP),
                totalRefraction.divide(divisor, 3, RoundingMode.HALF_UP),
                totalHectorLiter.divide(divisor, 3, RoundingMode.HALF_UP),
                totalSedimentation.divide(divisor, 3, RoundingMode.HALF_UP)
        );
    }

    /** Safely coerces a native query column value to {@link BigDecimal}. */
    private BigDecimal toBD(Object obj) {
        if (obj == null) return BigDecimal.ZERO;
        if (obj instanceof BigDecimal bd) return bd;
        if (obj instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return BigDecimal.ZERO;
    }
}

