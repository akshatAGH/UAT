/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.QualityCheckReport;
import com.upheadmanagment.millmitra.repository.helper.QualityCheckReportSummery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface QualityCheckReportRepo extends JpaRepository<QualityCheckReport, Long> {

    @Query("""
            select new com.upheadmanagment.millmitra.repository.helper.QualityCheckReportSummery(
                s.state,
                qcr.moisture,
                qcr.gluten,
                qcr.hectorLiter,
                qcr.sedimentationValue,
                qcr.refraction
               ) from QualityCheckReport qcr join SaudaBook s on s.id = qcr.saudaId where qcr .createdAt between :startDate and :endDate and qcr.deleted = false
            """)
    List<QualityCheckReportSummery> findAllByCreatedAtBetween(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
}
