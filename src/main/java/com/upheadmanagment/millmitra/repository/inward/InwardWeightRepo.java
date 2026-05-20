/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.InwardWeight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface InwardWeightRepo extends JpaRepository<InwardWeight, Long> {
    boolean existsByShipmentId(Long shipmentId);

    List<InwardWeight> findAllByDeletedFalse();


    List<InwardWeight> findAllByNetWeightIsNotNullAndNetWeightGreaterThanAndCreatedAtBetweenAndDeletedFalse(BigDecimal netWeight, LocalDateTime fromDate, LocalDateTime toDate);

    @Query(value = """
            SELECT sb.state AS state_id, SUM(iw.net_weight) AS net_weight
            FROM inward_weight iw
            JOIN inbound_details ib ON ib.shipment_id = iw.shipment_id
            JOIN sauda_book sb ON sb.id = ib.sauda_id
            WHERE iw.created_at BETWEEN :startDate AND :endDate
              AND iw.deleted = 'false'
              AND ib.deleted = 'false'
              AND sb.deleted = 'false'
              AND ib.sauda_status IN (:status)
              AND JSON_CONTAINS(ib.mill_ids, CAST(:millId AS JSON), '$')
              AND ib.sauda_id IN (:saudaIds)
            GROUP BY sb.state
            """, nativeQuery = true)
    List<Object[]> findAllByCreatedAtBetweenAndDeletedFalseNative(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millId") Long millId,
            @Param("saudaIds") List<Long> saudaIds,
            @Param("status") List<String> status);


    @Query(value = """
            SELECT sb.state AS state_id, SUM(iw.net_weight) AS net_weight
            FROM inward_weight iw
            JOIN inbound_details ib ON ib.shipment_id = iw.shipment_id
            JOIN sauda_book sb ON sb.id = ib.sauda_id
            WHERE iw.created_at <= :requestTime
              AND iw.deleted = 'false'
              AND ib.deleted = 'false'
              AND sb.deleted = 'false'
              AND ib.sauda_status IN (:status)
              AND JSON_CONTAINS(ib.mill_ids, CAST(:millId AS JSON), '$')
            GROUP BY sb.state
            """, nativeQuery = true)
    List<Object[]> findAllByCreatedAtBetweenAndDeletedFalseNative(
            @Param("requestTime") LocalDateTime requestTime,
            @Param("millId") Long millId,
            @Param("status") List<String> status);
}