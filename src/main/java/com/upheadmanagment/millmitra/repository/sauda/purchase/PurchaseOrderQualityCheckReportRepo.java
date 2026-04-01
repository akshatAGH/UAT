/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.purchase.qc.PurchaseOrderQualityCheckReport;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PurchaseOrderQualityCheckReportRepo extends JpaRepository<PurchaseOrderQualityCheckReport, Long> {
    List<PurchaseOrderQualityCheckReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to);

    List<PurchaseOrderQualityCheckReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to, Pageable pageable);
}
