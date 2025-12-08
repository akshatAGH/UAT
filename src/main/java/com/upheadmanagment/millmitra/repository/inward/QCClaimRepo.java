/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.qc.QCClaim;
import com.upheadmanagment.millmitra.repository.helper.QCClaimSummery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface QCClaimRepo extends JpaRepository<QCClaim, Long> {
    Optional<QCClaim> findByQualityCheckReportId(Long qualityCheckReportId);

    @Query("""
                select new com.upheadmanagment.millmitra.repository.helper.QCClaimSummery(
                    s.state,
                    qc.moistureClaimPercentage,
                    qc.glutenClaimPercentage,
                    qc.refractionClaimPercentage,
                    qc.hectorLiterClaimPercentage,
                    qc.sedimentationValueClaimPercentage
                ) from QCClaim qc join QualityCheckReport qcr on qcr.id = qc.qualityCheckReportId join SaudaBook s on s.id = qcr.saudaId join BhaavResponse br on br.id = s.bhaavResponseId
                where qc.createdAt between :startDate and :endDate and qc.deleted = false and br.millId = :millIds
            """)
    List<QCClaimSummery> findAllByCreatedAtBetweenAndDeletedFalse(@Param("startDate") LocalDateTime startDate,
                                                                  @Param("endDate") LocalDateTime endDate,
                                                                  @Param("millIds") Long millIds);
}
