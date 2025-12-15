/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */


package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.Adjustment;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.production.ProductionLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AdjustmentRepo extends JpaRepository<Adjustment, Long> {
    List<Adjustment> findAllByShiftIdAndCreatedAtBetween(String shiftId, LocalDateTime createdAt, LocalDateTime createdAt2);

    List<Adjustment> findAllByShiftIdAndDeletedFalse(String shiftId);

    List<Adjustment> findByShiftIdAndProductAndProductionLineInAndDeletedFalse(String shiftId, ProductBagMapping productBagMapping, List<ProductionLine> productionLines);

    Optional<Adjustment> findByShiftIdAndProductAndProductionLineAndDeletedFalse(String shiftIdLog, ProductBagMapping productBagMapping, ProductionLine productionLine);
}
