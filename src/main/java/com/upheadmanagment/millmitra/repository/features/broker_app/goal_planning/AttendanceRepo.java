/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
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
                SELECT * FROM attendance a WHERE a.deleted = false
                AND (:userId IS NULL OR a.user_id = :userId)
                AND (:status IS NULL OR a.attendance_status = :status)
                AND (
                        :search IS NULL OR TRIM(:search) = ''
                        OR EXISTS (
                            SELECT 1 FROM users u
                            WHERE u.id = a.user_id
                              AND (
                                LOWER(COALESCE(u.first_name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(COALESCE(u.last_name, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(COALESCE(u.username, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                                OR COALESCE(u.phone_no, '') LIKE CONCAT('%', :search, '%')
                              )
                        )
                    )
                AND (
                        (:attendanceDate IS NOT NULL AND a.attendance_date = :attendanceDate)
                        OR
                        (:attendanceDate IS NULL
                            AND (:startDate IS NULL OR a.attendance_date >= :startDate)
                            AND (:endDate IS NULL OR a.attendance_date <= :endDate)
                        )
                    )
                AND (:millIds IS NULL OR JSON_OVERLAPS(a.associated_mill_ids, cast(:millIds as JSON)))
            """, nativeQuery = true)
    Page<Attendance> findAllByDeletedFalse(
            @Param("userId") Long userId,
            @Param("attendanceDate") LocalDate attendanceDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("status") String status,
            @Param("search") String search,
            @Param("millIds") String millIds,
            Pageable pageable);

    @Query("""
            SELECT a FROM Attendance a WHERE a.deleted = false
            AND a.userId = :userId
            AND a.createdAt >= :startOfDay
            AND a.createdAt < :endOfDay
            ORDER BY a.createdAt DESC
            LIMIT 1
            """)
    Optional<Attendance> findTodayLatestByUserId(
            @Param("userId") Long userId,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay
    );

    @Query("""
            SELECT a FROM Attendance a WHERE a.deleted = false
            AND a.attendanceDate = :date
            AND a.checkInTime IS NOT NULL
            AND a.checkOutTime IS NULL
            """)
    List<Attendance> findAllWithoutCheckOut(@Param("date") LocalDate date);

    Optional<Attendance> findByUserIdAndAttendanceDate(Long userId, LocalDate attendanceDate);

    @Query(value = """
                SELECT DISTINCT a.user_id FROM attendance a WHERE a.deleted = false
                AND (
                    (:attendanceDate IS NOT NULL AND a.attendance_date = :attendanceDate)
                    OR
                    (:attendanceDate IS NULL
                        AND (:startDate IS NULL OR a.attendance_date >= :startDate)
                        AND (:endDate IS NULL OR a.attendance_date <= :endDate)
                    )
                )
            """, nativeQuery = true)
    List<Long> findUserIdsWithAttendance(
            @Param("attendanceDate") LocalDate attendanceDate,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("""
            SELECT a FROM Attendance a WHERE a.deleted = false
            AND a.userId = :userId
            AND a.attendanceDate BETWEEN :startDate AND :endDate
            ORDER BY a.attendanceDate ASC
            """)
    List<Attendance> findByUserIdAndDateRange(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

}
