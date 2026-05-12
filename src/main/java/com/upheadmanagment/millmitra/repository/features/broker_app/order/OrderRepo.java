/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.order;

import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface OrderRepo extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByIdAndDeletedFalse(Long id);

    List<Order> findAllByDeletedFalse();

    List<Order> findAllByOrderDateBetweenAndDeletedFalse(LocalDate fromDate, LocalDate toDate);

    // Defensive: some environments store `deleted` as text/json; native query keeps "get-all" stable.
    @Query(value = """
            SELECT * FROM sales_orders o
            WHERE (
                o.deleted IS NULL
                OR o.deleted = false
                OR o.deleted = 0
                OR LOWER(REPLACE(CAST(o.deleted AS CHAR), '\"', '')) = 'false'
            )
            """, nativeQuery = true)
    List<Order> findAllNotDeletedNative();

    @Query(value = """
            SELECT COUNT(*) FROM sales_orders o
            WHERE (
                o.deleted IS NULL
                OR o.deleted = false
                OR o.deleted = 0
                OR LOWER(REPLACE(CAST(o.deleted AS CHAR), '\"', '')) = 'false'
            )
            """, nativeQuery = true)
    Long countNotDeletedNative();

    @Query(value = "SELECT DATABASE()", nativeQuery = true)
    String currentDatabase();

    @Query(value = "SELECT COUNT(*) FROM sales_orders", nativeQuery = true)
    Long countAllNative();

    @Query(value = "SELECT @@hostname", nativeQuery = true)
    String serverHostname();

    @Query(value = "SELECT @@port", nativeQuery = true)
    Integer serverPort();

    @Query(value = "SELECT @@server_uuid", nativeQuery = true)
    String serverUuid();

    @Query("SELECT DISTINCT o.visitId FROM Order o WHERE o.deleted = false AND o.visitId IS NOT NULL " +
            "AND (:fromDate IS NULL OR o.createdAt >= :fromDate) " +
            "AND (:toDate IS NULL OR o.createdAt <= :toDate)")
    Set<Long> findAllVisitIdsByDateRange(@Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate);

    @Query(value = """
            SELECT o FROM Order o
            WHERE o.deleted = false
            AND (o.createdBy IN :createdByIds)
            AND (o.createdAt BETWEEN :startDate AND :endDate)
            """)
    List<Order> findAllByCreatedByInAndCreatedAtBetweenAndDeletedFalse(
            @Param("createdByIds") List<Long> createdByIds,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("""
            SELECT new com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO(
                o.createdBy,
                d.productBagMappingId,
                SUM(d.quantity)
            )
            FROM Order o
            JOIN o.productWiseDetails d
            WHERE o.deleted = false
            AND (o.createdBy IN :createdByIds)
            AND (o.createdAt BETWEEN :startDate AND :endDate)
            GROUP BY o.createdBy, d.productBagMappingId
            """)
    List<com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.OrderAggregationDTO> findOrderAggregations(
            @Param("createdByIds") List<Long> createdByIds,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
