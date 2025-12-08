/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.production.SmallPackingShiftReport;
import com.upheadmanagment.millmitra.entity.settings.production.TimeFormat;
import com.upheadmanagment.millmitra.enums.production.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SmallPackingShiftReportRepo extends JpaRepository<SmallPackingShiftReport, Long> {
    Optional<SmallPackingShiftReport> findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(ProductBagMapping productBagMapping, ProductionLine mill, TimeFormat timeFrame, String shiftId);

    Optional<SmallPackingShiftReport> findByShiftIdAndDeletedFalse(String shiftId);


    List<SmallPackingShiftReport> findAllByTimeFormatInAndShiftIdAndDeletedFalse(List<TimeFormat> timeFormats, String shiftId);

    @Query(value = "SELECT * FROM small_packing_shift_report s WHERE JSON_OVERLAPS(s.associated_mill_ids, CAST(:millIds AS JSON)) AND s.time_format_id IN (" +
            " SELECT tf.id FROM time_format tf WHERE tf.id IN :timeFormatIds) AND s.shift_id = :shiftId AND s.deleted = false ORDER BY s.created_at DESC ", nativeQuery = true)
    List<SmallPackingShiftReport> findAllByTimeFormatInAndShiftIdAndMillIdAndDeletedFalse(
            @Param("timeFormatIds") List<Long> timeFormatIds,
            @Param("shiftId") String shiftId,
            @Param("millIds") String millIds);

    @Query("""
                SELECT sr
                FROM SmallPackingShiftReport sr
                WHERE sr.product.id = :productIds
                  AND sr.mill.id = :millId
                  AND sr.shiftId = :shiftId
            """)
    List<SmallPackingShiftReport> findAllByProductIdsAndMillAndShiftId(
            @Param("productIds") Long productId,
            @Param("millId") Long millId,
            @Param("shiftId") String shiftId
    );

    List<SmallPackingShiftReport> findAllByTimeFormatAndShiftIdAndProductionLineInAndDeletedFalse(TimeFormat timeFormat, String shiftId, List<ProductionLine> productionLines);

    List<SmallPackingShiftReport> findAllByShiftProperties_ShiftAndShiftIdAndProductionLineInAndDeletedFalse(Shift shift, String shiftId, List<ProductionLine> productionLines);

}

