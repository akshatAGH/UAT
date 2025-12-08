/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.Reprocessing;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReprocessingRepo extends JpaRepository<Reprocessing, Long> {
    List<Reprocessing> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime localDateTime, LocalDateTime now);

    Optional<Reprocessing> findByShiftId(String shiftId);

    Optional<Reprocessing> findByShiftIdAndDeletedFalse(String shiftId);

    @Query(
            value = "SELECT * FROM reprocessing i WHERE  JSON_OVERLAPS(i.associated_mill_ids, CAST(:associatedMillIds AS JSON)) AND i.created_at BETWEEN :createdAtAfter AND :createdAtBefore AND i.deleted = 'false'",
            nativeQuery = true
    )
    List<Reprocessing> findAllByCreatedAtBetweenAndDeletedFalseAndAssociatedMillIdsIn(
            @Param("createdAtAfter") LocalDateTime createdAtAfter,
            @Param("createdAtBefore") LocalDateTime createdAtBefore,
            @Param("associatedMillIds") String associatedMillIds
    );
}

// Collect all data create at between ProductionService.calculateFinalShiftStartTime(LocalDateTime.now()) and ProductionService.calculateFinalShiftEndTime(LocalDateTime.now()) from ReprocessingRepo