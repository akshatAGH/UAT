/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.inward.UnloadingReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UnloadingReportRepo extends JpaRepository<UnloadingReport, Long> {

    @Query("SELECT COUNT(r) > 0 FROM UnloadingReport r WHERE r.id = :id")
    boolean unloadingReportExists(Long id);

    Page<UnloadingReport> findByDeletedFalse(Pageable pageable);

    List<UnloadingReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate);


    @Query(
            value = "SELECT * FROM unloading_report i WHERE  JSON_OVERLAPS(i.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore AND i.deleted = 'false'",
            nativeQuery = true
    )
    List<UnloadingReport> findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("associatedMillIds") String associatedMillIds
    );

    List<UnloadingReport> findAllByTotalBagsIsNotNullAndTotalBagsGreaterThanAndCreatedAtBetweenAndDeletedFalse(Long totalBagsIsGreaterThan, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

    @Query(value = """
            SELECT DISTINCT ur.* FROM unloading_report ur
            INNER JOIN inbound_details b ON b.unloading_report_id = ur.id AND b.deleted = false
            WHERE ur.deleted = 'false'
            AND b.sauda_status IN (:saudaStatuses)
            AND (
              CASE
                WHEN ur.total_bags IS NOT NULL AND ur.total_bags > 0 THEN ur.updated_at
                ELSE b.payment_completion_time
              END
            ) BETWEEN :fromDate AND :toDate
            """, nativeQuery = true)
    List<UnloadingReport> findAllByInwardSummaryDateBetweenAndDeletedFalse(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    @Query(value = """
            SELECT DISTINCT ur.* FROM unloading_report ur
            INNER JOIN inbound_details b ON b.unloading_report_id = ur.id AND b.deleted = false
            WHERE ur.deleted = 'false'
            AND b.sauda_status IN (:saudaStatuses)
            AND JSON_OVERLAPS(b.mill_ids, CAST(:millIds AS JSON))
            AND (
              CASE
                WHEN ur.total_bags IS NOT NULL AND ur.total_bags > 0 THEN ur.updated_at
                ELSE b.payment_completion_time
              END
            ) BETWEEN :fromDate AND :toDate
            """, nativeQuery = true)
    List<UnloadingReport> findAllByInwardSummaryDateBetweenAndDeletedFalseAndMillIdsWithin(
            @Param("saudaStatuses") List<String> saudaStatuses,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds);

}
