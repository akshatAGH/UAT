/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sync;

import com.upheadmanagment.millmitra.dto.request_response.sync.WeightSyncRequest;
import com.upheadmanagment.millmitra.entity.inward.InboundDetails;
import com.upheadmanagment.millmitra.entity.inward.Shipment;
import com.upheadmanagment.millmitra.entity.sync.WeightSync;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.sync.WeightSyncRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Service for handling weight sync data received from weighbridge machines.
 *
 * <p><b>Tare-weight merge logic:</b><br>
 * When the incoming payload carries a {@code tareWeight} (non-null / non-zero), the service
 * searches for an existing record that matches the same {@code truckNumber} and whose
 * {@code timestamp} falls on the same calendar day <em>or</em> the previous calendar day
 * relative to the incoming timestamp, and whose {@code tareWeight} is still null or zero.
 * If such a record is found, its tare weight is updated in place instead of inserting a
 * new row.  If no matching record exists, a new row is inserted normally.
 *
 * <p>Gross-weight pushes always create a new record.
 *
 * @author SUNIT MAL
 * @since 11-03-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WeightSyncService {

    // Keep linkage window tightly bounded; never match stale rows beyond 2 days.
    private static final long LINKAGE_WINDOW_DAYS = 2L;

    private final WeightSyncRepo weightSyncRepo;
    private final ShipmentRepo shipmentRepo;
    private final InboundDetailsRepo inboundDetailsRepo;

    /**
     * Persists a weight sync payload.
     *
     * @param request the incoming weight sync payload
     * @return the persisted (new or updated) {@link WeightSync} entity
     */
    @Transactional
    public WeightSync saveWeightSync(WeightSyncRequest request) {
        LocalDateTime effectiveTimestamp = request.getTimestamp() != null ? request.getTimestamp() : LocalDateTime.now();
        request.setTimestamp(effectiveTimestamp);

        log.info("WeightSync received | truck: {} | gross: {} | tare: {} | timestamp: {}",
                request.getTruckNumber(), request.getGrossWeight(),
                request.getTareWeight(), request.getTimestamp());

        boolean hasGross = request.getGrossWeight() != null
                && request.getGrossWeight().compareTo(BigDecimal.ZERO) != 0;
        boolean hasTare = request.getTareWeight() != null
                && request.getTareWeight().compareTo(BigDecimal.ZERO) != 0;

        // Both gross and tare received together → store directly without merge lookup
        if (hasGross && hasTare) {
            log.info("Both gross and tare weights present in single payload for truck={}; inserting directly",
                    request.getTruckNumber());
            return insertNew(request);
        }

        if (hasTare) {
            return handleTareWeight(request);
        }

        // Gross-weight push (or payload with no tare) → always insert a new record
        return insertNew(request);
    }

    // ------------------------------------------------------------------
    // private helpers
    // ------------------------------------------------------------------

    /**
     * Tare-weight path:
     * Look for an existing gross-weight record for the same truck on the same day
     * or 1 day prior where tare is still missing, then update it.
     * Fall back to a new insert if nothing is found.
     */
    private WeightSync handleTareWeight(WeightSyncRequest request) {
        LocalDateTime incomingTs = request.getTimestamp();
        LinkageIds linkageIds = resolveLinkageIds(request.getTruckNumber(), incomingTs);

        // search window: start of previous day → end of current day
        LocalDateTime windowStart = incomingTs.toLocalDate().minusDays(1).atStartOfDay();
        LocalDateTime windowEnd   = incomingTs.toLocalDate().plusDays(1).atStartOfDay(); // exclusive upper bound

        Optional<WeightSync> existing = weightSyncRepo.findPendingTareRecord(
                request.getTruckNumber(), windowStart, windowEnd);

        if (existing.isPresent()) {
            WeightSync record = existing.get();
            log.info("Tare merge: updating existing WeightSync id={} (truck={}) with tareWeight={}",
                    record.getId(), record.getTruckNumber(), request.getTareWeight());
            record.setTareWeight(request.getTareWeight());
            if (record.getShipmentId() == null) {
                record.setShipmentId(linkageIds.shipmentId());
            }
            if (record.getInwardId() == null) {
                record.setInwardId(linkageIds.inwardId());
            }
            WeightSync saved = weightSyncRepo.save(record);
            log.info("WeightSync id={} updated with tare weight", saved.getId());
            return saved;
        }

        log.info("No pending gross-weight record found for truck={}; inserting new tare-only row", request.getTruckNumber());
        return insertNew(request);
    }

    /** Creates and persists a brand-new WeightSync row from the request. */
    private WeightSync insertNew(WeightSyncRequest request) {
        LinkageIds linkageIds = resolveLinkageIds(request.getTruckNumber(), request.getTimestamp());

        WeightSync entity = WeightSync.builder()
                .truckNumber(request.getTruckNumber())
                .grossWeight(request.getGrossWeight())
                .tareWeight(request.getTareWeight())
                .timestamp(request.getTimestamp())
                .shipmentId(linkageIds.shipmentId())
                .inwardId(linkageIds.inwardId())
                .build();

        WeightSync saved = weightSyncRepo.save(entity);
        log.info("WeightSync inserted with id: {}", saved.getId());
        return saved;
    }

    private LinkageIds resolveLinkageIds(String truckNumber, LocalDateTime referenceTs) {
        if (!StringUtils.hasText(truckNumber) || referenceTs == null) {
            return LinkageIds.empty();
        }

        LocalDateTime windowStart = referenceTs.minusDays(LINKAGE_WINDOW_DAYS);
        Optional<Shipment> shipment = shipmentRepo
                .findTopByTruckNumberIgnoreCaseAndDeletedFalseAndCreatedAtBetweenOrderByCreatedAtDesc(
                        truckNumber.trim(), windowStart, referenceTs.plusSeconds(1));

        if (shipment.isEmpty()) {
            return LinkageIds.empty();
        }

        Long shipmentId = shipment.get().getId();
        Optional<InboundDetails> inbound = inboundDetailsRepo.findTopByShipmentIdAndDeletedFalseOrderByCreatedAtDesc(shipmentId);

        Long inwardId = inbound.map(InboundDetails::getId).orElse(null);
        return new LinkageIds(shipmentId, inwardId);
    }

    private record LinkageIds(Long shipmentId, Long inwardId) {
        private static LinkageIds empty() {
            return new LinkageIds(null, null);
        }
    }
}

