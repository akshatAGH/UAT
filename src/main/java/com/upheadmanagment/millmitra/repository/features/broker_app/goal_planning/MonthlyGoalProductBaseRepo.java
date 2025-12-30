/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * MonthlyGoalProductBaseRepo repository interface for managing MonthlyGoalProductBase entities.
 *
 * @author SUNIT MAL
 * @since 12-29-25
 */
@Repository
public interface MonthlyGoalProductBaseRepo extends JpaRepository<MonthlyGoalProductBase, Long> {

    Optional<MonthlyGoalProductBase> findByIdAndDeletedFalse(Long id);

    @Query("SELECT mgpb FROM MonthlyGoalProductBase mgpb " +
            "JOIN MonthlyGoal mg ON mgpb.monthlyGoalId = mg.id " +
            "WHERE mgpb.deleted = false " +
            "AND mg.deleted = false " +
            "AND (:month IS NULL OR mg.monthOfYear = :month) " +
            "AND (:year IS NULL OR mg.year = :year) " +
            "AND (:productBagMappingId IS NULL OR mgpb.productBagMappingId = :productBagMappingId)")
    Page<MonthlyGoalProductBase> findByMonthBases(
            @Param("month") long month,
            @Param("year") long year,
            @Param("productBagMappingId") Long productBagMappingId,
            Pageable pageable);

    List<MonthlyGoalProductBase> findAllByMonthlyGoalIdAndDeletedFalse(Long monthlyGoalId);

    List<MonthlyGoalProductBase> findAllByMonthlyGoalIdInAndDeletedFalse(Collection<Long> monthlyGoalIds);

    boolean existsByMonthlyGoalIdAndProductBagMappingIdAndDeletedFalse(Long monthlyGoalId, Long productBagMappingId);
}

