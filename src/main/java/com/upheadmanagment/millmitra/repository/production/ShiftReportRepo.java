/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.ShiftReport;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.enums.production.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftReportRepo extends JpaRepository<ShiftReport, Long> {

    Optional<ShiftReport> findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalseAndChakkiTrue(ProductBagMapping product, ProductionLine productionLine, TimeFormat timeFormat, String shiftId);

    Optional<ShiftReport> findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(ProductBagMapping product, ProductionLine productionLine, TimeFormat timeFormat, String shiftId);

    List<ShiftReport> findAllByTimeFormatAndShiftIdAndProductionLineInAndDeletedFalse(TimeFormat timeFormat, String shiftId, List<ProductionLine> productionLines);

    List<ShiftReport> findAllByShiftProperties_ShiftAndShiftIdAndProductionLineInAndDeletedFalse(Shift shift, String shiftId, List<ProductionLine> productionLines);

    Optional<ShiftReport> findByShiftIdAndTimeFormatAndProductIsNullAndProductionLineIsNullAndDeletedFalse(String shiftId, TimeFormat timeFormat);

    @Query(value = "SELECT * FROM shift_report s WHERE JSON_OVERLAPS(s.associated_mill_ids, CAST(:millIds AS JSON)) AND s.time_format_id IN (" +
            " SELECT tf.id FROM time_format tf WHERE tf.id IN :timeFormatIds) AND s.shift_id = :shiftId AND s.deleted = false ORDER BY s.created_at DESC ", nativeQuery = true)
    List<ShiftReport> findAllByTimeFormatInAndShiftIdAndMillIdAndDeletedFalse(
            @Param("timeFormatIds") List<Long> timeFormatIds,
            @Param("shiftId") String shiftId,
            @Param("millIds") String millIds);

    @Query("""
                SELECT sr
                FROM ShiftReport sr
                WHERE sr.product.id = :productIds
                  AND sr.mill.id = :millId
                  AND sr.shiftId = :shiftId
            """)
    List<ShiftReport> findAllByProductIdsAndMillAndShiftId(
            @Param("productIds") Long productId,
            @Param("millId") Long millId,
            @Param("shiftId") String shiftId
    );

    boolean existsByProductAndShiftIdAndDeletedFalse(ProductBagMapping productBagMapping, String shiftId);

    @Query("""
                SELECT sr
                FROM ShiftReport sr
                WHERE sr.createdAt between :createdAtAfter and :createdAtBefore
                  AND sr.deleted = false
            """)
    List<ShiftReport> findAllByCreatedAtBetweenAndDeletedFalse(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore);
}


