/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
import com.upheadmanagment.millmitra.enums.features.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * AttendanceRepo repository interface for managing Attendance entities.
 *
 * @author AKSHAT GARG
 * @since 15-12-25
 */
@Repository
public interface AttendanceRepo extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByIdAndDeletedFalse(Long id);

    // NOTE: Using JPQL with FUNCTION to call the JSON_OVERLAPS database function. This avoids using a native query
    // while delegating the JSON overlap logic to the underlying database. The :millIds parameter may be provided
    // as a JSON string or a collection depending on how Hibernate binds it; keep the calling code consistent.
    @Query(value = """
        SELECT a FROM Attendance a WHERE a.deleted = false
        AND (:salesExecutiveId IS NULL OR a.salesExecutiveId = :salesExecutiveId)
        AND (:status IS NULL OR a.attendanceStatus = :status)
        AND (
                (:attendanceDate IS NOT NULL AND FUNCTION('DATE', a.createdAt) = :attendanceDate)
                OR
                (:attendanceDate IS NULL
                    AND (:startDate IS NULL OR FUNCTION('DATE', a.createdAt) >= :startDate)
                    AND (:endDate IS NULL OR FUNCTION('DATE', a.createdAt) <= :endDate)
                )
            )
        AND (:millIds IS NULL OR FUNCTION('JSON_OVERLAPS', a.associatedMillIds, :millIds) = true)
    """)
    Page<Attendance> findAllByDeletedFalse(
            @Param("salesExecutiveId") Long salesExecutiveId,
            @Param("attendanceDate") LocalDate attendanceDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") AttendanceStatus status,
            @Param("millIds") List<Long> millIds,
            Pageable pageable);

//    @Query("""
//           SELECT a FROM Attendance a WHERE a.deleted = false
//           AND a.salesExecutiveId = :salesExecutiveId
//           ORDER BY a.createdAt DESC
//           """)
//    Optional<Attendance> findLatestBySalesExecutiveId(Long salesExecutiveId);

    @Query("""
       SELECT a FROM Attendance a WHERE a.deleted = false
       AND a.salesExecutiveId = :salesExecutiveId
       AND a.createdAt >= :startOfDay
       AND a.createdAt < :endOfDay
       ORDER BY a.createdAt DESC
       """)
    Optional<Attendance> findTodayLatestBySalesExecutiveId(
            @Param("salesExecutiveId") Long salesExecutiveId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay,
            Pageable pageable
    );


}
