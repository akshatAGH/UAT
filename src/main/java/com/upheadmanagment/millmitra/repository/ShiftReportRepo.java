/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShiftReportRepo extends JpaRepository<ShiftReport, Long> {
    Optional<ShiftReport> findByShiftPropertiesAndDeletedFalse(ShiftProperties shiftProperties);

    Optional<ShiftReport> findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalseAndChakkiTrue(ProductBagMapping product, ProductionLine productionLine, TimeFormat timeFormat, String shiftId);

    Optional<ShiftReport> findByProductAndProductionLineAndTimeFormatAndShiftIdAndDeletedFalse(ProductBagMapping product, ProductionLine productionLine, TimeFormat timeFormat, String shiftId);

    List<ShiftReport> findAllByTimeFormatInAndShiftIdAndDeletedFalse(List<TimeFormat> timeFormat, String shiftId);
}


