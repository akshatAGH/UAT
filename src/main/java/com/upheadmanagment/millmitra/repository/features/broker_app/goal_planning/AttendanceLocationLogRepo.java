/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.AttendanceLocationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AttendanceLocationLogRepo repository interface for managing AttendanceLocationLog entities.
 *
 * @author GitHub Copilot
 * @since 21-01-26
 */
@Repository
public interface AttendanceLocationLogRepo extends JpaRepository<AttendanceLocationLog, Long> {

    @Query("""
            SELECT a FROM AttendanceLocationLog a 
            WHERE a.deleted = false 
            AND a.userId = :userId 
            """)
    Page<AttendanceLocationLog> findByUserIdAndTimeRange(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable
    );

    @Query("""
            SELECT a FROM AttendanceLocationLog a 
            WHERE a.deleted = false 
            AND a.attendanceId = :attendanceId
            """)
    Page<AttendanceLocationLog> findByAttendanceId(
            @Param("attendanceId") Long attendanceId,
            Pageable pageable
    );

    @Query("""
            SELECT a FROM AttendanceLocationLog a 
            WHERE a.deleted = false 
            AND a.userId = :userId
            LIMIT 1
            """)
    AttendanceLocationLog findLatestByUserId(@Param("userId") Long userId);

    @Query(value = """
            SELECT a.* FROM attendance_location_log a
            INNER JOIN (
                SELECT user_id, MAX(logged_at) as max_logged_at
                FROM attendance_location_log
                WHERE deleted = false
                AND user_id IN :userIds
                AND logged_at >= :sinceTime
                GROUP BY user_id
            ) latest ON a.user_id = latest.user_id AND a.logged_at = latest.max_logged_at
            WHERE a.deleted = false
            """, nativeQuery = true)
    List<AttendanceLocationLog> findLatestLocationsByUserIds(
            @Param("userIds") List<Long> userIds,
            @Param("sinceTime") LocalDateTime sinceTime
    );

    @Modifying
    @Transactional
    @Query("""
            UPDATE AttendanceLocationLog a 
            SET a.deleted = true 
            """)
    int deleteLogsOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    @Query("""
            SELECT COUNT(a) FROM AttendanceLocationLog a 
            WHERE a.deleted = false 
            AND a.userId = :userId 
            """)
    long countByUserIdAndTimeRange(
            @Param("userId") Long userId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
