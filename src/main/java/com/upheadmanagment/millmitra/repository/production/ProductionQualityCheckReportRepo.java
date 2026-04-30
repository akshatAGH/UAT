/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.qc.ProductionQualityCheckReport;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductionQualityCheckReportRepo extends JpaRepository<ProductionQualityCheckReport, Long> {
    List<ProductionQualityCheckReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to);

    List<ProductionQualityCheckReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to, Pageable pageable);

    List<ProductionQualityCheckReport> findAllByReferenceIdAndDeletedFalse(Long referenceId);

    List<ProductionQualityCheckReport> findAllByReferenceIdAndShiftIdAndDeletedFalse(Long referenceId, String shiftId);

    List<ProductionQualityCheckReport> findAllByReferenceIdAndShiftIdAndProductBagMappingIdInAndDeletedFalse(Long referenceId, String shiftId, List<Long> productBagMappingIds);

    List<ProductionQualityCheckReport> findAllByReferenceIdAndShiftIdAndProductBagMappingIdIsNullAndDeletedFalse(Long referenceId, String shiftId);

    Optional<ProductionQualityCheckReport> findByReferenceIdAndShiftIdAndProductBagMappingIdAndDeletedFalse(Long referenceId, String shiftId, Long productBagMappingId);
}
