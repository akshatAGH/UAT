/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sync;

import com.upheadmanagment.millmitra.entity.sync.WeightSync;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository for WeightSync entity.
 *
 * @author SUNIT MAL
 * @since 11-03-26
 */
@Repository
public interface WeightSyncRepo extends JpaRepository<WeightSync, Long> {

    /**
     * Finds the most recent gross-weight record for a truck where:
     * <ul>
     *   <li>truck number matches</li>
     *   <li>timestamp is on the same date or 1 day prior to {@code from}</li>
     *   <li>tare weight is still null or zero (not yet filled)</li>
     * </ul>
     * Used to merge an incoming tare-weight push into an existing gross-weight row.
     */
    @Query("""
            SELECT w FROM WeightSync w
            WHERE w.truckNumber = :truckNumber
              AND w.timestamp >= :from
              AND w.timestamp < :until
              AND (w.tareWeight IS NULL OR w.tareWeight = 0)
              AND w.grossWeight IS NOT NULL
            ORDER BY w.timestamp DESC
            LIMIT 1
            """)
    Optional<WeightSync> findPendingTareRecord(
            @Param("truckNumber") String truckNumber,
            @Param("from") LocalDateTime from,
            @Param("until") LocalDateTime until
    );

    /**
     * Finds the most recent tare-weight record for a truck where:
     * <ul>
     *   <li>truck number matches</li>
     *   <li>timestamp is within the given window</li>
     *   <li>gross weight is still null or zero (not yet filled)</li>
     * </ul>
     * Used to merge an incoming gross-weight push into an existing tare-weight row.
     */
    @Query("""
            SELECT w FROM WeightSync w
            WHERE w.truckNumber = :truckNumber
              AND w.timestamp >= :from
              AND w.timestamp < :until
              AND (w.grossWeight IS NULL OR w.grossWeight = 0)
              AND w.tareWeight IS NOT NULL
            ORDER BY w.timestamp DESC
            LIMIT 1
            """)
    Optional<WeightSync> findPendingGrossRecord(
            @Param("truckNumber") String truckNumber,
            @Param("from") LocalDateTime from,
            @Param("until") LocalDateTime until
    );

    /**
     * Finds the best WeightSync record for a given inwardId where deleted = false.
     * <p>Priority rules (to handle cases where multiple rows share the same inwardId):
     * <ol>
     *   <li>Prefer the row that has <b>both</b> grossWeight and tareWeight present (non-null / non-zero).</li>
     *   <li>Among ties, return the most recently created row.</li>
     * </ol>
     */
    @Query("""
            SELECT w FROM WeightSync w
            WHERE w.inwardId = :inwardId
              AND w.deleted = false
            ORDER BY
              CASE WHEN (w.grossWeight IS NOT NULL AND w.grossWeight <> 0
                         AND w.tareWeight IS NOT NULL  AND w.tareWeight <> 0)
                   THEN 0 ELSE 1 END ASC,
              w.createdAt DESC
            LIMIT 1
            """)
    Optional<WeightSync> findByInwardIdAndDeletedFalse(@Param("inwardId") Long inwardId);

    @Query("""
            SELECT w FROM WeightSync w
            WHERE w.dispatchWeightId = :dispatchWeightId
              AND w.deleted = false
            ORDER BY
              CASE WHEN (w.grossWeight IS NOT NULL AND w.grossWeight <> 0
                         AND w.tareWeight IS NOT NULL  AND w.tareWeight <> 0)
                   THEN 0 ELSE 1 END ASC,
              w.createdAt DESC
            LIMIT 1
            """)
    Optional<WeightSync> findByDispatchWeightIdAndDeletedFalse(@Param("dispatchWeightId") Long dispatchWeightId);

    Optional<WeightSync> findTopByTruckNumberIgnoreCaseAndTimestampGreaterThanEqualAndTareWeightGreaterThanAndDeletedFalseOrderByTimestampDesc(
            String truckNumber,
            LocalDateTime from,
            BigDecimal tareWeight
    );
}

