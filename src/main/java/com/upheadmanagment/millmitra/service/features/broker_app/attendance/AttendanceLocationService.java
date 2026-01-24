/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.attendance;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.LocationLogRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.LiveLocationResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.LocationLogResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.AttendanceLocationLog;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.AttendanceLocationLogRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.AttendanceRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * AttendanceLocationService - Service for managing attendance location tracking.
 * Automatically logs location at regular intervals and deletes logs older than 7 days.
 *
 * @author GitHub Copilot
 * @since 21-01-26
 */
@Service
@Slf4j
public class AttendanceLocationService extends BrokerAppBaseService {

    private final AttendanceLocationLogRepo locationLogRepo;
    private final AttendanceRepo attendanceRepo;
    private final PlatformTransactionManager transactionManager;
    private final TaskExecutor attendanceLoggingExecutor;

    public AttendanceLocationService(AttendanceLocationLogRepo locationLogRepo,
                                     AttendanceRepo attendanceRepo,
                                     PlatformTransactionManager transactionManager,
                                     @Qualifier("attendanceLoggingExecutor") TaskExecutor attendanceLoggingExecutor) {
        this.locationLogRepo = locationLogRepo;
        this.attendanceRepo = attendanceRepo;
        this.transactionManager = transactionManager;
        this.attendanceLoggingExecutor = attendanceLoggingExecutor;
    }

    /**
     * Log location for the authenticated user
     */
    @Transactional
    public LocationLogResponse logLocation(LocationLogRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        AttendanceLocationLog locationLog = modelMapper.map(request, AttendanceLocationLog.class);
        locationLog.setUserId(user.getId());
        locationLog.setDeleted(false);

        AttendanceLocationLog savedLog = locationLogRepo.save(locationLog);
        return mapLocationLogToDTO(savedLog, user);
    }

    /**
     * Log location with attendance tracking - automatically fetches today's attendance and links location
     */
    public LocationLogResponse logLocationWithAttendance(LocationLogRequest request) throws AppException, InvalidArgumentException {
        // Capture user in the main thread to propagate to async task
        final User currentUser = userAuthProvider.getUser();

        CompletableFuture<LocationLogResponse> future = CompletableFuture.supplyAsync(
                () -> runInTransaction(() -> {
                    try {
                        return logLocationWithAttendanceInternal(request, currentUser);
                    } catch (AppException | InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                }),
                attendanceLoggingExecutor
        );

        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException("Location logging task was interrupted");
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException && cause.getCause() != null) {
                cause = cause.getCause();
            }
            if (cause instanceof AppException appException) {
                throw appException;
            }
            if (cause instanceof InvalidArgumentException invalidArgumentException) {
                throw invalidArgumentException;
            }
            throw new AppException(cause != null ? cause.getMessage() : "Failed to log location with attendance");
        }
    }

    private LocationLogResponse logLocationWithAttendanceInternal(LocationLogRequest request, User currentUser) throws AppException, InvalidArgumentException {
        User user = request.getUserId() != null
                ? userRepo.findById(request.getUserId()).orElse(currentUser)
                : currentUser;

        // Get today's attendance for the user
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();

        Optional<Attendance> todayAttendance = attendanceRepo.findTodayLatestByUserId(user.getId(), todayStart, todayEnd);

        AttendanceLocationLog locationLog = modelMapper.map(request, AttendanceLocationLog.class);
        locationLog.setUserId(user.getId());
        locationLog.setDeleted(false);

        // Link to attendance if exists
        todayAttendance.ifPresent(attendance -> locationLog.setAttendanceId(attendance.getId()));

        AttendanceLocationLog savedLog = locationLogRepo.save(locationLog);

        LocationLogResponse response = mapLocationLogToDTO(savedLog, user);

        // Add attendance info to response if available
        if (todayAttendance.isPresent()) {
            log.info("Location log linked to attendance ID: {} for user ID: {}",
                    todayAttendance.get().getId(), user.getId());
        } else {
            log.warn("No attendance record found for user ID: {} on date: {}",
                    user.getId(), LocalDate.now());
        }

        return response;
    }

    /**
     * Get location history for a user
     */
    public CustomResponseWithPage<List<LocationLogResponse>, Map<String, Object>> getLocationHistory(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer page,
            Integer size) throws AppException, InvalidArgumentException {

        Long requestingUserId = userAuthProvider.getUser().getId();
        Long effectiveUserId;

        // Check permissions
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) ||
                userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            effectiveUserId = userId != null ? userId : requestingUserId;
        } else {
            effectiveUserId = requestingUserId;
        }

        // Default time range if not provided
        if (startTime == null) {
            startTime = LocalDate.now().atStartOfDay();
        }
        if (endTime == null) {
            endTime = LocalDateTime.now();
        }

        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size)
                ? PageRequest.of(page, size)
                : PageRequest.of(0, 100);

        Page<AttendanceLocationLog> locationLogs = locationLogRepo.findByUserIdAndTimeRange(
                effectiveUserId, startTime, endTime, pageable);

        User targetUser = userRepo.findById(effectiveUserId).orElse(null);

        List<LocationLogResponse> responses = locationLogs.getContent().stream()
                .map(log -> mapLocationLogToDTO(log, targetUser))
                .toList();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("totalLogs", locationLogs.getTotalElements());
        metadata.put("startTime", startTime);
        metadata.put("endTime", endTime);

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(locationLogs.getNumber(), locationLogs.getTotalElements(), locationLogs.getTotalPages()),
                metadata
        );
    }

    /**
     * Get live location tracking for multiple users
     */
    public List<LiveLocationResponse> getLiveLocations(List<Long> userIds) throws AppException, InvalidArgumentException {

        // Check permissions - only ADMIN and SALE_HEAD can track multiple users
        if (!userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name()) &&
                !userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            throw new AppException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        if (userIds == null || userIds.isEmpty()) {
            throw new InvalidArgumentException("User list cannot be empty");
        }

        // Get locations updated in last 5 minutes
        LocalDateTime sinceTime = LocalDateTime.now().minusMinutes(5);

        List<AttendanceLocationLog> latestLogs = locationLogRepo.findLatestLocationsByUserIds(userIds, sinceTime);

        // Get user information
        Set<Long> logUserIds = latestLogs.stream()
                .map(AttendanceLocationLog::getUserId)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userRepo.findAllById(logUserIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        // Get today's attendance for these users
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();

        Map<Long, Attendance> attendanceMap = new HashMap<>();
        for (Long userId : logUserIds) {
            attendanceRepo.findTodayLatestByUserId(userId, todayStart, todayEnd)
                    .ifPresent(att -> attendanceMap.put(userId, att));
        }

        return latestLogs.stream()
                .map(log -> mapToLiveLocationResponse(log, userMap.get(log.getUserId()),
                        attendanceMap.get(log.getUserId())))
                .collect(Collectors.toList());
    }

    /**
     * Get location logs for a specific attendance record
     */
    public CustomResponseWithPage<List<LocationLogResponse>, Map<String, Object>> getLocationsByAttendance(
            Long attendanceId,
            Integer page,
            Integer size) throws AppException {

        Attendance attendance = attendanceRepo.findByIdAndDeletedFalse(attendanceId)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size)
                ? PageRequest.of(page, size)
                : PageRequest.of(0, 100);

        Page<AttendanceLocationLog> locationLogs = locationLogRepo.findByAttendanceId(attendanceId, pageable);

        User user = userRepo.findById(attendance.getUserId()).orElse(null);

        List<LocationLogResponse> responses = locationLogs.getContent().stream()
                .map(log -> mapLocationLogToDTO(log, user))
                .toList();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("totalLogs", locationLogs.getTotalElements());
        metadata.put("attendanceDate", attendance.getAttendanceDate());
        metadata.put("checkInTime", attendance.getCheckInTime());
        metadata.put("checkOutTime", attendance.getCheckOutTime());

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(locationLogs.getNumber(), locationLogs.getTotalElements(), locationLogs.getTotalPages()),
                metadata
        );
    }

    /**
     * Scheduled task to delete location logs older than 7 days
     * Runs daily at 2 AM
     */
    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupOldLocationLogs() {
        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(7);
        int deletedCount = locationLogRepo.deleteLogsOlderThan(cutoffDate);
        log.info("Deleted {} location logs older than {}", deletedCount, cutoffDate);
    }

    /**
     * Helper method to map AttendanceLocationLog to LocationLogResponse
     */
    private LocationLogResponse mapLocationLogToDTO(AttendanceLocationLog log, User user) {
        LocationLogResponse response = modelMapper.map(log, LocationLogResponse.class);
        if (user != null) {
            response.setUser(modelMapper.map(user, UserDTO.class));
        }
        return response;
    }

    /**
     * Helper method to map to LiveLocationResponse
     */
    private LiveLocationResponse mapToLiveLocationResponse(AttendanceLocationLog log, User user, Attendance attendance) {
        LiveLocationResponse response = new LiveLocationResponse();
        response.setUserId(log.getUserId());
        response.setLatitude(log.getLatitude());
        response.setLongitude(log.getLongitude());

        if (user != null) {
            String fullName = (user.getFirstName() != null ? user.getFirstName() : "") +
                    " " + (user.getLastName() != null ? user.getLastName() : "");
            response.setUserName(fullName.trim());
            response.setUserPhone(user.getPhoneNo());
            response.setUserRole(user.getActiveRole() != null ? user.getActiveRole().name() : null);
        }

        if (attendance != null) {
            response.setAttendanceId(attendance.getId());
            response.setAttendanceStatus(attendance.getAttendanceStatus() != null
                    ? attendance.getAttendanceStatus().name() : null);
        }

        return response;
    }

    private <T> T runInTransaction(Supplier<T> action) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        return template.execute(status -> action.get());
    }
}
