/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.plan;

import com.upheadmanagment.millmitra.entity.features.broker_app.plan.MarketPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MarketPlanRepo extends JpaRepository<MarketPlan, Long> {

    Optional<MarketPlan> findByIdAndDeletedFalse(Long id);

    List<MarketPlan> findAllByDeletedFalse();

    @Query("""
            SELECT mp FROM MarketPlan mp
            WHERE mp.deleted = FALSE
            AND (:userId IS NULL OR mp.userId = :userId)
            ORDER BY mp.plannedDate DESC
            """)
    List<MarketPlan> findAllByUserIdAndDeletedFalse(
            @Param("userId") Long userId
    );

    @Query("""
            SELECT mp FROM MarketPlan mp
            WHERE mp.deleted = FALSE
            AND (:userId IS NULL OR mp.userId = :userId)
            AND (:routeId IS NULL OR mp.routeId = :routeId)
            AND mp.plannedDate = :plannedDate
            """)
    List<MarketPlan> findByUserIdRouteIdAndPlannedDate(
            @Param("userId") Long userId,
            @Param("routeId") Long routeId,
            @Param("plannedDate") LocalDate plannedDate
    );

    @Query("""
            SELECT mp FROM MarketPlan mp
            WHERE mp.deleted = FALSE
            AND mp.userId = :userId
            AND mp.plannedDate BETWEEN :startDate AND :endDate
            ORDER BY mp.plannedDate DESC
            """)
    List<MarketPlan> findByUserIdAndDateRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT mp FROM MarketPlan mp
            WHERE mp.deleted = FALSE
            AND mp.routeId = :routeId
            ORDER BY mp.plannedDate DESC
            """)
    List<MarketPlan> findByRouteIdAndDeletedFalse(@Param("routeId") Long routeId);

    @Query("""
            SELECT mp FROM MarketPlan mp
            WHERE mp.deleted = FALSE
            AND mp.associatedTrader = :traderId
            ORDER BY mp.plannedDate DESC
            """)
    List<MarketPlan> findByAssociatedTraderAndDeletedFalse(@Param("traderId") Long traderId);
}

