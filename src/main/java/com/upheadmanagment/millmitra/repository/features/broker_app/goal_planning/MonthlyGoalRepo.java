/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * MonthlyGoalRepo repository interface for managing MonthlyGoal entities.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@Repository
public interface MonthlyGoalRepo extends JpaRepository<MonthlyGoal, Long> {

    Optional<MonthlyGoal> findByIdAndDeletedFalse(Long id);

    @Query("""
            SELECT mg FROM MonthlyGoal mg WHERE mg.deleted = false
            AND (:salesExecutiveId IS NULL OR mg.salesExecutiveId = :salesExecutiveId)
            AND (:monthOfYear IS NULL OR mg.monthOfYear = :monthOfYear)
            AND (:year IS NULL OR mg.year = :year)
            """)
    Page<MonthlyGoal> findAllByDeletedFalse(
            @Param("salesExecutiveId") Long salesExecutiveId,
            @Param("monthOfYear") Integer monthOfYear,
            @Param("year") Integer year,
            Pageable pageable);

    @Query("""
            SELECT mg FROM MonthlyGoal mg WHERE mg.deleted = false
            AND mg.salesExecutiveId IN :salesExecutiveIds
            AND (:monthOfYear IS NULL OR mg.monthOfYear = :monthOfYear)
            AND (:year IS NULL OR mg.year = :year)
            """)
    Page<MonthlyGoal> findAllBySalesExecutiveIdInAndDeletedFalse(
            @Param("salesExecutiveIds") List<Long> salesExecutiveIds,
            @Param("monthOfYear") Integer monthOfYear,
            @Param("year") Integer year,
            Pageable pageable);

//    Optional<MonthlyGoal> findBySalesExecutiveIdAndProductBagMappingIdAndMonthOfYearAndYearAndDeletedFalse(
//            Long salesExecutiveId, Long productBagMappingId, int monthOfYear, int year);

    List<MonthlyGoal> findAllBySalesExecutiveIdInAndMonthOfYearAndYearAndDeletedFalse(
            List<Long> salesExecutiveIds, int monthOfYear, int year);

    Optional<MonthlyGoal> findBySalesExecutiveIdAndMonthOfYearAndYearAndDeletedFalse(
            Long salesExecutiveId, int monthOfYear, int year);

//    List<MonthlyGoal> findAllByProductBagMappingIdInAndMonthOfYearAndYearAndDeletedFalse(
//            List<Long> productBagMappingIds, int monthOfYear, int year);

    List<MonthlyGoal> findAllByPartyIdInAndMonthOfYearAndYearAndDeletedFalse(
            List<Long> partyIds, int monthOfYear, int year);

    List<MonthlyGoal> findAllByMonthOfYearAndYearAndDeletedFalse(
            int monthOfYear, int year);
}
