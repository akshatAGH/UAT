/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.qc.QualityCheckReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface QualityCheckReportRepo extends JpaRepository<QualityCheckReport, Long> {

    @Query(value = """
            SELECT
                sb.state AS state,
                qcr.moisture AS moisture,
                qcr.gluten AS gluten,
                qcr.hector_liter AS hectorLiter,
                qcr.sedimentation_value AS sedimentationValue,
                qcr.refraction AS refraction
            FROM
                `quality-check-report` qcr
            JOIN
                sauda_book sb ON sb.id = qcr.sauda_id
            JOIN
                shipment s ON s.id = qcr.shipment_id
            WHERE
                qcr.created_at BETWEEN :startDate AND :endDate
                AND qcr.deleted = 'false'
                AND sb.deleted = 'false'
                AND s.deleted = 'false'
                AND JSON_CONTAINS(s.associated_mill_ids, CAST(:millIds AS JSON), '$')
            """, nativeQuery = true)
    List<Object[]> findAllByCreatedAtBetweenNative(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds
    );

    List<QualityCheckReport> findByShipmentIdAndDeletedFalse(Long shipmentId);

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE `quality-check-report` SET hidden = :hidden WHERE sauda_id = :saudaId", nativeQuery = true)
    void setHiddenBySaudaId(@Param("saudaId") Long saudaId, @Param("hidden") boolean hidden);
}
