/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.TotalShiftReport;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.enums.production.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TotalShiftReportRepo extends JpaRepository<TotalShiftReport, Long> {
    List<TotalShiftReport> findAllByDeletedFalse();

    List<TotalShiftReport> findAllByShiftIdAndDeletedFalse(String shiftId);

    Optional<TotalShiftReport> findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(String shiftId, Shift shift, ProductBagMapping product, ProductionLine productionLine);

    Optional<TotalShiftReport> findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(Shift shift, String shiftId, ProductBagMapping product, ProductionLine productionLine);

    Optional<TotalShiftReport> findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalseAndChakkiTrue(Shift shift, String shiftId, ProductBagMapping product, ProductionLine productionLine);

    List<TotalShiftReport> findAllByShiftIdAndShiftAndDeletedFalseAndChakkiTrue(String shiftId, Shift shift);

    List<TotalShiftReport> findByShiftIdAndProductAndProductionLineAndDeletedFalse(String shiftId, ProductBagMapping product, ProductionLine productionLine);

    boolean existsByProductAndShiftIdAndDeletedFalse(ProductBagMapping product, String shiftId);

    List<TotalShiftReport> findAllByShiftIdAndProductionLineInAndDeletedFalse(String shiftId, List<ProductionLine> productionLines);

    List<TotalShiftReport> findAllByShiftIdAndShiftAndProductionLineInAndDeletedFalse(String shiftId, Shift shift, List<ProductionLine> productionLine);
}
