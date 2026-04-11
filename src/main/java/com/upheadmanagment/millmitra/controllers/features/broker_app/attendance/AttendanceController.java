/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.attendance;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.AttendanceRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.CheckInRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.AttendanceResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.enums.features.AttendanceStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.attendance.AttendanceService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * AttendanceController - Controller for managing attendance records.
 *
 * @author AKSHAT GARG
 * @since 15-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final MassagesUtil massagesUtil;

    /**
     * getAllAttendanceRecords - Retrieves all attendance records with pagination and optional filters.
     */
    @GetMapping("/get-all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllAttendanceRecords(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String search,
            @RequestParam(name = "salesExecutiveId", required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) AttendanceStatus status,
            @RequestParam(required = false) Boolean teamtracking,
            @RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.getAllAttendanceRecords(page, size, search, userId, attendanceDate, startDate, endDate, status, teamtracking, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * getAttendanceRecordsByDate - Retrieves all attendance records for a specific date.
     */
    @GetMapping("/get-all-by-date")
    public ResponseEntity<Object> getAttendanceRecordsByDate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.getAttendanceRecordsByDate(attendanceDate));
        return ResponseEntity.ok(response);
    }

    /**
     * getAttendanceById - Retrieves a specific attendance record by its ID.
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getAttendanceById(
            @RequestParam(required = false) Long id) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.getAttendanceById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-user-and-date")
    public ResponseEntity<Object> getAttendanceByUserAndDate(
            @RequestParam Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.getAttendanceByUserAndDate(userId, attendanceDate, page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * yourAttendanceHistory - Retrieves the attendance history for the currently authenticated user.
     */
    @GetMapping("/your-attendance-history")
    public ResponseEntity<Object> yourAttendanceHistory(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) AttendanceStatus status) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.yourAttendanceHistory(page, size, attendanceDate, startDate, endDate, status));
        return ResponseEntity.ok(response);
    }


    /**
     * checkIn - Creates a new attendance record (check-in).
     */
    @PostMapping("/check-in")
    @TrackFeature("ATTENDANCE_CHECK_IN")
    public ResponseEntity<GlobalResponse<AttendanceResponse>> attendanceCheckIn(@RequestBody CheckInRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<AttendanceResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.attendanceCheckIn(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * checkOut - Updates an existing attendance record with check-out details.
     */
    @PostMapping("/check-out")
    @TrackFeature("ATTENDANCE_CHECK_OUT")
    public ResponseEntity<GlobalResponse<AttendanceResponse>> attendanceCheckOut() throws AppException, InvalidArgumentException {
        GlobalResponse<AttendanceResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.attendanceCheckOut());
        return ResponseEntity.ok(response);
    }

    /**
     * updateAttendanceRecord - Updates an existing attendance record.
     */
    @PutMapping("/update")
    @TrackFeature("ATTENDANCE_UPDATE")
    public ResponseEntity<GlobalResponse<AttendanceResponse>> updateAttendanceRecord(@RequestBody AttendanceRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<AttendanceResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(attendanceService.updateAttendanceRecord(request));
        return ResponseEntity.ok(response);
    }

}
