/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.service.features.broker_app.attendance;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.AttendanceRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.CheckInRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.AttendanceResponse;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.AttendanceStatus;
import com.upheadmanagment.millmitra.enums.features.DayOfWeek;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.AttendanceRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.re_assign.VisitRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AttendanceService - Service for managing attendance records.
 *
 * @author AKSHAT GARG
 * @since 15-12-25
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AttendanceService extends BrokerAppBaseService {

    private final AttendanceRepo attendanceRepo;
    private final VisitRepo visitRepo;

    public AttendanceResponse attendanceCheckIn(CheckInRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();

        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();

        // If an attendance entry for today already exists, return the existing mapped response instead of creating a new one
        Optional<Attendance> existing = attendanceRepo.findTodayLatestByUserId(user.getId(), start, end);
        if (existing.isPresent()) {
            return mapToDTO(existing.get(), user);
        }

//        // Temporarily disabled: check-in cutoff validation at 11:30 AM.
//        // Validate if time is after 11:00 AM then user not able to check in
//        if (LocalTime.now().isAfter(LocalTime.of(11, 30))) {
//            throw new AppException(massagesUtil.languageProcess("attendance.checkIn.after.time.message", new Object[]{"11:30 AM"}));
//        }

        Attendance attendance = modelMapper.map(request, Attendance.class);
        attendance.setDeleted(false);
        attendance.setUserId(user.getId());
        attendance.setAttendanceDate(LocalDate.now());
        attendance.setDayOfWeek(DayOfWeek.valueOf(LocalDate.now().getDayOfWeek().name()));
        attendance.setCheckInTime(LocalTime.now());
        attendance.setAttendanceStatus(AttendanceStatus.PRESENT);
        Attendance savedAttendance = attendanceRepo.save(attendance);
        return mapToDTO(savedAttendance, user);
    }

    public AttendanceResponse attendanceCheckOut() throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();

        Attendance existingAttendance = attendanceRepo.findTodayLatestByUserId(user.getId(), start, end)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        if (!user.getId().equals(existingAttendance.getUserId())) {
            throw new AppException(massagesUtil.languageProcess("global.access.denied.message", null));
        }
        existingAttendance.setCheckOutTime(LocalTime.now());
        Attendance updatedAttendance = attendanceRepo.save(existingAttendance);
        return mapToDTO(updatedAttendance, user);
    }

    public AttendanceResponse updateAttendanceRecord(AttendanceRequest request) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        Attendance existingAttendance = attendanceRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));

        if (!user.getId().equals(existingAttendance.getUserId())) {
            throw new AppException(massagesUtil.languageProcess("global.access.denied.message", null));
        }

        PartialUpdateUtil.updateIfNotNull(request.getCurrentLocation(), existingAttendance::setCurrentLocation);
        PartialUpdateUtil.updateIfNotNull(request.getCheckInTime(), existingAttendance::setCheckInTime);
        PartialUpdateUtil.updateIfNotNull(request.getCheckOutTime(), existingAttendance::setCheckOutTime);
        PartialUpdateUtil.updateIfNotNull(request.getStatus(), existingAttendance::setAttendanceStatus);

        Attendance updatedAttendance = attendanceRepo.save(existingAttendance);
        return mapToDTO(updatedAttendance, user);
    }

    @SneakyThrows
    public CustomResponseWithPage<List<AttendanceResponse>, HashMap<String, Integer>> getAllAttendanceRecords(Integer page, Integer size, String search, Long userId,
                                                                                                              LocalDate attendanceDate, LocalDate startDate, LocalDate endDate, AttendanceStatus status, Boolean teamtracking, Long millId) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();
        Page<Attendance> attendancePage;

        Long effectiveUserId;
        List<Long> millIds;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            effectiveUserId = userId;
            millIds = millId != null ? List.of(millId) : null;
        } else if (userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            effectiveUserId = userId;
            millIds = userAuthProvider.getUserDetails().getMills();
        } else {
            effectiveUserId = userAuthProvider.getUser().getId();
            millIds = userAuthProvider.getUserDetails().getMills();
        }

        String statusStr = status != null ? status.name() : null;
        String millIdsJson = millIds != null ? objectMapper.writeValueAsString(millIds) : null;

        attendancePage = attendanceRepo.findAllByDeletedFalse(effectiveUserId, attendanceDate, startDate, endDate, statusStr, search, millIdsJson, pageable);
        Set<Long> userIds = attendancePage.getContent().stream()
                .map(Attendance::getUserId)
                .collect(Collectors.toSet());
        Map<Long, User> users = userRepo.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        List<AttendanceResponse> responses = new ArrayList<>(attendancePage.getContent().stream()
                .map(e -> this.mapToDTO(e, users.getOrDefault(e.getUserId(), null)))
                .toList());

        if (teamtracking != null && teamtracking.equals(Boolean.TRUE)) {
            List<LocalDate> attendanceDates = attendancePage.getContent().stream()
                    .map(Attendance::getCreatedAt)
                    .map(LocalDateTime::toLocalDate)
                    .distinct()
                    .sorted()
                    .toList();

            if (!attendanceDates.isEmpty()) {
                LocalDateTime startDateTime = attendanceDates.get(0).atStartOfDay();
                LocalDateTime endDateTime = attendanceDates.get(attendanceDates.size() - 1).plusDays(1).atStartOfDay();

                Map<LocalDate, List<Map<Long, Visit>>> visitMap = visitRepo.findLatestVisitPerUserPerDay(attendancePage.getContent().stream()
                                .map(Attendance::getUserId).collect(Collectors.toSet()), startDateTime, endDateTime)
                        .stream().collect(
                                Collectors.groupingBy(v -> v.getCreatedAt().toLocalDate(),
                                        Collectors.mapping(v -> Map.of(v.getUserId(), v), Collectors.toList()))
                        );

                responses.forEach(response -> {
                    LocalDate attendanceRecordDate = response.getAttendanceDate();
                    List<Map<Long, Visit>> visitsForDate = visitMap.get(attendanceRecordDate);
                    if (visitsForDate != null) {
                        for (Map<Long, Visit> visitEntry : visitsForDate) {
                            if (visitEntry.containsKey(response.getUserId())) {
                                Visit visit = visitEntry.get(response.getUserId());
                                response.setLatitude(visit.getLatitude());
                                response.setLongitude(visit.getLongitude());
                                break;
                            }
                        }
                    }
                });
            }
        }

        // Compute attended and absent counts based on attendance status in existing records
        long attendedCountLong = attendancePage.getContent().stream()
                .filter(a -> a.getAttendanceStatus() != null && a.getAttendanceStatus().equals(AttendanceStatus.PRESENT))
                .count();
        long absentFromRecordsCount = attendancePage.getContent().stream()
                .filter(a -> a.getAttendanceStatus() != null && a.getAttendanceStatus().equals(AttendanceStatus.ABSENT))
                .count();

        // ---- Compute truly absent users (SALE_MANAGER + SALE_HEAD who have no attendance record) ----
        // Only compute absent users when filtering by a single specific user is NOT requested,
        // so that we show all team members who didn't mark attendance.
        if (effectiveUserId == null && pageable.isUnpaged()) {
            // Determine the sales-team users scoped to relevant mills
            List<User> salesTeamUsers;
            if (millIds != null && !millIds.isEmpty()) {
                salesTeamUsers = userRepo.findAllByRolesInAndMillIdsIn(
                        List.of(Roles.SALE_MANAGER, Roles.SALE_HEAD), millIds);
            } else {
                salesTeamUsers = userRepo.findAllByRolesIn(List.of(Roles.SALE_MANAGER, Roles.SALE_HEAD));
            }

            // Find user IDs that already have an attendance record in the queried period
            List<Long> userIdsWithAttendance = attendanceRepo.findUserIdsWithAttendance(attendanceDate, startDate, endDate);
            Set<Long> attendedUserIds = new HashSet<>(userIdsWithAttendance);

            // Build synthetic ABSENT entries for sales-team users without any attendance record
            List<AttendanceResponse> absentResponses = salesTeamUsers.stream()
                    .filter(u -> !attendedUserIds.contains(u.getId()))
                    .map(u -> {
                        AttendanceResponse absentResponse = new AttendanceResponse();
                        absentResponse.setUserId(u.getId());
                        absentResponse.setAttendanceStatus(AttendanceStatus.ABSENT);
                        // Use queried date for attendanceDate; default to today if none specified
                        LocalDate resolvedDate = attendanceDate != null ? attendanceDate
                                : (endDate != null ? endDate : LocalDate.now());
                        absentResponse.setAttendanceDate(resolvedDate);
                        absentResponse.setDayOfWeek(DayOfWeek.valueOf(resolvedDate.getDayOfWeek().name()));
                        absentResponse.setUser(super.mapFromUserEntity(u));
                        return absentResponse;
                    })
                    .toList();

            responses.addAll(absentResponses);

            // absentCount = explicit ABSENT records + users with no record at all
            absentFromRecordsCount += absentResponses.size();
        }

        HashMap<String, Integer> responseMap = new HashMap<>();
        responseMap.put("attendedCount", (int) attendedCountLong);
        responseMap.put("absentCount", (int) absentFromRecordsCount);


        return new CustomResponseWithPage<>(
                responses,
                new Pagination(attendancePage.getNumber(), attendancePage.getTotalElements(), attendancePage.getTotalPages()),
                responseMap
        );
    }

    /**
     * Retrieves the attendance history for the currently authenticated user.
     *
     * @param page           Optional page number for pagination.
     * @param size           Optional page size for pagination.
     * @param attendanceDate Optional specific date to filter.
     * @param startDate      Optional start date for date range filter.
     * @param endDate        Optional end date for date range filter.
     * @param status         Optional attendance status filter.
     * @return CustomResponseWithPage containing the user's attendance history.
     */
    @SneakyThrows
    public CustomResponseWithPage<List<AttendanceResponse>, Object> yourAttendanceHistory(Integer page, Integer size,
                                                                                          LocalDate attendanceDate, LocalDate startDate, LocalDate endDate, AttendanceStatus status) {
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();

        User user = userAuthProvider.getUser();
        Long userId = user.getId();
        List<Long> millIds = userAuthProvider.getUserDetails().getMills();

        String statusStr = status != null ? status.name() : null;
        String millIdsJson = millIds != null ? objectMapper.writeValueAsString(millIds) : null;

        Page<Attendance> attendancePage = attendanceRepo.findAllByDeletedFalse(userId, attendanceDate, startDate, endDate, statusStr, null, millIdsJson, pageable);

        List<AttendanceResponse> responses = attendancePage.getContent().stream()
                .map(e -> this.mapToDTO(e, user))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(attendancePage.getNumber(), attendancePage.getTotalElements(), attendancePage.getTotalPages()),
                null
        );
    }

    @SneakyThrows
    public CustomResponseWithPage<List<AttendanceResponse>, Object> getAttendanceRecordsByDate(LocalDate attendanceDate) {
        // Always return unpaged (all records for the date)
        Pageable pageable = Pageable.unpaged();
        Page<Attendance> attendancePage;

        User currentUser = userAuthProvider.getUser();
        Long effectiveUserId;
        List<Long> millIds;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            effectiveUserId = null;
            millIds = null;
        } else if (userAuthProvider.getUserDetails().getRoles().contains(Roles.SALE_HEAD.name())) {
            effectiveUserId = null;
            millIds = userAuthProvider.getUserDetails().getMills();
        } else {
            effectiveUserId = currentUser.getId();
            millIds = userAuthProvider.getUserDetails().getMills();
        }

        String millIdsJson = millIds != null ? objectMapper.writeValueAsString(millIds) : null;
        attendancePage = attendanceRepo.findAllByDeletedFalse(effectiveUserId, attendanceDate, null, null, null, null, millIdsJson, pageable);

        // Fetch user details for mapping
        Set<Long> userIds = attendancePage.getContent().stream()
                .map(Attendance::getUserId)
                .collect(Collectors.toSet());
        Map<Long, User> users = userRepo.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        List<AttendanceResponse> responses = attendancePage.getContent().stream()
                .map(e -> this.mapToDTO(e, users.getOrDefault(e.getUserId(), null)))
                .toList();

        // Compute attended and absent counts based on attendance status
        long attendedCountLong = attendancePage.getContent().stream()
                .filter(a -> a.getAttendanceStatus() != null && a.getAttendanceStatus().equals(AttendanceStatus.PRESENT))
                .count();
        long absentCountLong = attendancePage.getContent().stream()
                .filter(a -> a.getAttendanceStatus() != null && a.getAttendanceStatus().equals(AttendanceStatus.ABSENT))
                .count();

        HashMap<String, Integer> responseMap = new HashMap<>();
        responseMap.put("attendedCount", (int) attendedCountLong);
        responseMap.put("absentCount", (int) absentCountLong);

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(attendancePage.getNumber(), attendancePage.getTotalElements(), attendancePage.getTotalPages()),
                responseMap
        );
    }

    /**
     * Retrieves an attendance record by its ID.
     *
     * @param id The ID of the attendance record.
     * @return AttendanceResponse containing the attendance details.
     * @throws AppException if the attendance record is not found.
     */
    public AttendanceResponse getAttendanceById(Long id) throws AppException {
        Attendance attendance = attendanceRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
        User user = userRepo.findByIdAndDeletedFalse(attendance.getUserId())
                .orElse(null);
        return mapToDTO(attendance, user);
    }

    /**
     * Retrieves an attendance record by user ID and attendance date.
     * If attendanceDate is null, returns all attendance records for that user in pagination.
     *
     * @param userId         The ID of the user.
     * @param attendanceDate The date of the attendance record (optional).
     * @param page           Optional page number for pagination (used when attendanceDate is null).
     * @param size           Optional page size for pagination (used when attendanceDate is null).
     * @return CustomResponseWithPage containing attendance record(s).
     * @throws AppException if the attendance record is not found.
     */
    @SneakyThrows
    public CustomResponseWithPage<List<AttendanceResponse>, Object> getAttendanceByUserAndDate(Long userId, LocalDate attendanceDate, Integer page, Integer size) throws AppException {
        // If attendanceDate is provided, return single record wrapped as a paginated response
        if (attendanceDate != null) {
            Attendance attendance = attendanceRepo.findByUserIdAndAttendanceDate(userId, attendanceDate)
                    .orElseThrow(() -> new AppException(massagesUtil.languageProcess("global.entity.not.found.message")));
            User user = userRepo.findByIdAndDeletedFalse(attendance.getUserId()).orElse(null);
            AttendanceResponse dto = mapToDTO(attendance, user);
            Pagination pagination = new Pagination(0, 1L, 1);
            return new CustomResponseWithPage<>(List.of(dto), pagination, null);
        }

        // When attendanceDate is null, return paginated attendance records for the given userId
        Pageable pageable = Objects.nonNull(page) && Objects.nonNull(size) ? PageRequest.of(page, size) : Pageable.unpaged();

        // Determine mills accessible to the caller (to reuse repository filtering behavior).
        List<Long> millIds = userAuthProvider.getUserDetails().getMills();
        String millIdsJson = millIds != null ? objectMapper.writeValueAsString(millIds) : null;

        Page<Attendance> attendancePage = attendanceRepo.findAllByDeletedFalse(userId, null, null, null, null, null, millIdsJson, pageable);

        // Fetch user details for mapping
        User user = userRepo.findByIdAndDeletedFalse(userId).orElse(null);

        List<AttendanceResponse> responses = attendancePage.getContent().stream()
                .map(e -> this.mapToDTO(e, user))
                .toList();

        return new CustomResponseWithPage<>(
                responses,
                new Pagination(attendancePage.getNumber(), attendancePage.getTotalElements(), attendancePage.getTotalPages()),
                null
        );
    }

    /**
     * Scheduled task to automatically check out users who haven't marked check-out at end of day.
     * Runs every day at 11:59 PM (23:59)
     * Sets check-out time to 23:59:59 for all users who checked in but didn't check out.
     */
    @Scheduled(cron = "0 59 23 * * ?")
    @Transactional
    public void autoCheckOutAtEndOfDay() {
        try {
            LocalDate today = LocalDate.now();
            List<Attendance> attendancesWithoutCheckOut = attendanceRepo.findAllWithoutCheckOut(today);

            if (attendancesWithoutCheckOut.isEmpty()) {
                log.info("No attendance records found without check-out for date: {}", today);
                return;
            }

            LocalTime endOfDayTime = LocalTime.of(23, 59, 59);
            int autoCheckedOutCount = 0;

            for (Attendance attendance : attendancesWithoutCheckOut) {
                attendance.setCheckOutTime(endOfDayTime);
                attendanceRepo.save(attendance);
                autoCheckedOutCount++;
                log.debug("Auto checked-out user {} at {}", attendance.getUserId(), endOfDayTime);
            }

            log.info("Successfully auto checked-out {} users at end of day for date: {}", autoCheckedOutCount, today);
        } catch (Exception e) {
            log.error("Error occurred during auto check-out process: ", e);
        }
    }


}
