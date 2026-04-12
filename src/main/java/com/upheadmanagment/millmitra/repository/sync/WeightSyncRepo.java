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

    Optional<WeightSync> findByInwardIdAndDeletedFalse(Long id);

    Optional<WeightSync> findTopByTruckNumberIgnoreCaseAndTimestampGreaterThanEqualAndTareWeightGreaterThanAndDeletedFalseOrderByTimestampDesc(
            String truckNumber,
            LocalDateTime from,
            BigDecimal tareWeight
    );
}

