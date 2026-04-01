/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * DailyGoalRepo repository interface for managing DailyGoal entities.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Repository
public interface DailyGoalRepo extends JpaRepository<DailyGoal, Long> {

    Optional<DailyGoal> findByIdAndDeletedFalse(Long id);

    @Query("""
            SELECT dg FROM DailyGoal dg WHERE dg.deleted = false 
            AND (:salesExecutiveId IS NULL OR dg.salesExecutiveId = :salesExecutiveId)
            AND (:goalDate IS NULL OR dg.goalDate = :goalDate)
            AND (:startDate IS NULL OR dg.goalDate >= :startDate)
            AND (:endDate IS NULL OR dg.goalDate <= :endDate)
            """)
    Page<DailyGoal> findAllByDeletedFalse(
            @Param("salesExecutiveId") Long salesExecutiveId,
            @Param("goalDate") LocalDate goalDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    @Query("""
            SELECT dg FROM DailyGoal dg WHERE dg.deleted = false 
            AND dg.salesExecutiveId IN :salesExecutiveIds
            AND (:goalDate IS NULL OR dg.goalDate = :goalDate)
            AND (:startDate IS NULL OR dg.goalDate >= :startDate)
            AND (:endDate IS NULL OR dg.goalDate <= :endDate)
            """)
    Page<DailyGoal> findAllBySalesExecutiveIdInAndDeletedFalse(
            @Param("salesExecutiveIds") List<Long> salesExecutiveIds,
            @Param("goalDate") LocalDate goalDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);

    Optional<DailyGoal> findBySalesExecutiveIdAndGoalDateAndDeletedFalse(Long salesExecutiveId, LocalDate goalDate);
}

