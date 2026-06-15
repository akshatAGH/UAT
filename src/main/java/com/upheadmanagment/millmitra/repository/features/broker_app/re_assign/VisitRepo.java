/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.repository.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing Visit entities.
 * Provides methods to perform CRUD operations and custom queries on Visit data.
 */
@Repository
public interface VisitRepo extends JpaRepository<Visit, Long> {

    Optional<Visit> findByIdAndDeletedFalse(Long id);

    @Query(value = """
                SELECT * FROM visit v WHERE v.deleted = false
                AND (:userId IS NULL OR v.user_id = :userId)
                AND ( (:visitDate IS NULL OR DATE(v.visit_start) = :visitDate) OR DATE(v.re_visit_date) = :visitDate )
                AND (:status IS NULL OR JSON_CONTAINS(cast(:status as JSON), JSON_QUOTE(v.visit_status)))
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
                ORDER BY v.created_at DESC
            """,
            countQuery = """
                SELECT COUNT(*) FROM visit v WHERE v.deleted = false
                AND (:userId IS NULL OR v.user_id = :userId)
                AND ( (:visitDate IS NULL OR DATE(v.visit_start) = :visitDate) OR DATE(v.re_visit_date) = :visitDate )
                AND (:status IS NULL OR JSON_CONTAINS(cast(:status as JSON), JSON_QUOTE(v.visit_status)))
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
            """,
            nativeQuery = true)
    Page<Visit> findAllByFilter(
            @Param("userId") Long userId,
            @Param("visitDate") LocalDate visitDate,
            @Param("status") String status,
            @Param("millIds") String millIds,
            Pageable pageable
    );

    @Query(value = """
                SELECT * FROM visit v WHERE v.deleted = false
                AND (v.user_id = :userId)
                AND ( (:visitDate IS NULL OR DATE(v.visit_start) = :visitDate) OR DATE(v.re_visit_date) = :visitDate )
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
                ORDER BY v.created_at DESC
            """,
            countQuery = """
                SELECT COUNT(*) FROM visit v WHERE v.deleted = false
                AND (v.user_id = :userId)
                AND ( (:visitDate IS NULL OR DATE(v.visit_start) = :visitDate) OR DATE(v.re_visit_date) = :visitDate )
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
            """,
            nativeQuery = true)
    Page<Visit> findAllByFilter(
            @Param("userId") Long userId,
            @Param("visitDate") LocalDate visitDate,
            @Param("millIds") String millIds,
            Pageable pageable
    );

    @Query(value = """
                SELECT * FROM visit v WHERE v.deleted = false
                AND (:millIds IS NULL OR JSON_OVERLAPS( v.associated_mill_ids, cast(:millIds as JSON)) )
            """, nativeQuery = true)
    List<Visit> findAllByFilterGrouped(@Param("millIds") String millIds);

    Collection<Visit> findLatestVisitByUserIdInAndDeletedFalse(Collection<Long> userIds);

    @Query("""
            SELECT v
            FROM Visit v
            WHERE v.userId IN :userIds
              AND v.deleted = false
              AND v.createdAt BETWEEN :startDate AND :endDate
              AND v.createdAt = (
                   SELECT MAX(v2.createdAt)
                   FROM Visit v2
                   WHERE v2.userId = v.userId
                     AND v2.deleted = false
                     AND FUNCTION('DATE', v2.createdAt) = FUNCTION('DATE', v.createdAt)
              )
            ORDER BY v.userId, v.createdAt DESC
            """)
    List<Visit> findLatestVisitPerUserPerDay(
            @Param("userIds") Collection<Long> userIds,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    /**
     * Find all visits for a user within a date range (by visit start time)
     *
     * @param userId The user ID
     * @param startDate Start of date range
     * @param endDate End of date range
     * @return List of visits within the date range
     */
    @Query("""
            SELECT v
            FROM Visit v
            WHERE v.userId = :userId
              AND v.deleted = false
              AND v.visitStart BETWEEN :startDate AND :endDate
            ORDER BY v.visitStart DESC
            """)
    List<Visit> findByUserIdAndVisitStartBetweenAndDeletedFalse(
            @Param("userId") Long userId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );
}
