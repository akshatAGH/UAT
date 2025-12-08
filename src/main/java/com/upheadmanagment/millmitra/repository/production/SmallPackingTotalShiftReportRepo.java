/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import com.upheadmanagment.millmitra.entity.production.SmallPackingTotalShiftReport;
import com.upheadmanagment.millmitra.enums.production.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SmallPackingTotalShiftReportRepo extends JpaRepository<SmallPackingTotalShiftReport, Long> {
    Optional<SmallPackingTotalShiftReport> findByShiftAndShiftIdAndProductAndProductionLineAndDeletedFalse(Shift shift, String shiftId, ProductBagMapping productBagMapping, ProductionLine productionLine);

    List<SmallPackingTotalShiftReport> findAllByShiftIdAndShiftAndDeletedFalse(String shiftId, Shift shift);

    List<SmallPackingTotalShiftReport> findAllByShiftIdAndDeletedFalse(String shiftIdLog);

    Optional<SmallPackingTotalShiftReport> findByShiftIdAndShiftAndProductAndProductionLineAndDeletedFalse(String shiftIdLog, Shift shifts, ProductBagMapping productBagMapping, ProductionLine mill);

    List<SmallPackingTotalShiftReport> findByShiftIdAndProductAndProductionLineAndDeletedFalse(String shiftIdLog, ProductBagMapping productBagMapping, ProductionLine mill);

    List<SmallPackingTotalShiftReport> findAllByShiftIdAndProductionLineInAndDeletedFalse(String shiftId, List<ProductionLine> productionLines);

    List<SmallPackingTotalShiftReport> findAllByShiftIdAndShiftAndProductionLineInAndDeletedFalse(String shiftId, Shift shift, List<ProductionLine> productionLine);
}

