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

    @Query(value = """
                SELECT a FROM Attendance a WHERE a.deleted = false
                AND (:userId IS NULL OR a.userId = :userId)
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
            @Param("userId") Long userId,
            @Param("attendanceDate") LocalDate attendanceDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") AttendanceStatus status,
            @Param("millIds") List<Long> millIds,
            Pageable pageable);

    @Query("""
            SELECT a FROM Attendance a WHERE a.deleted = false
            AND a.userId = :userId
            AND a.createdAt >= :startOfDay
            AND a.createdAt < :endOfDay
            ORDER BY a.createdAt DESC
            """)
    Optional<Attendance> findTodayLatestByUserId(
            @Param("userId") Long userId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay,
            Pageable pageable
    );


}
