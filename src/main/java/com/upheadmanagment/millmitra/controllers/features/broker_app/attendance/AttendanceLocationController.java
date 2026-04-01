/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.controllers.features.broker_app.attendance;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.attendance.LocationLogRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.LiveLocationResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.LocationLogResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.attendance.AttendanceLocationService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AttendanceLocationController - Controller for managing attendance location tracking.
 *
 * @author GitHub Copilot
 * @since 21-01-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/attendance/location")
@RequiredArgsConstructor
public class AttendanceLocationController {

    private final AttendanceLocationService locationService;
    private final MassagesUtil massagesUtil;

    /**
     * Log location for the authenticated user (called every 1 minute from mobile app)
     */
    @PostMapping("/log")
    @TrackFeature("ATTENDANCE_LOCATION_LOG")
    public ResponseEntity<GlobalResponse<LocationLogResponse>> logLocation(
            @Valid @RequestBody LocationLogRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<LocationLogResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(locationService.logLocation(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get location history for a user
     */
    @GetMapping("/history")
    public ResponseEntity<Object> getLocationHistory(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(locationService.getLocationHistory(userId, startTime, endTime, page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Get live locations for specific users (real-time tracking)
     */
    @PostMapping("/live")
    @TrackFeature("ATTENDANCE_LOCATION_LIVE")
    public ResponseEntity<GlobalResponse<List<LiveLocationResponse>>> getLiveLocations(
            @RequestBody List<Long> userIds) throws AppException, InvalidArgumentException {
        GlobalResponse<List<LiveLocationResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(locationService.getLiveLocations(userIds));
        return ResponseEntity.ok(response);
    }
    
    /**
     * Get location logs for a specific attendance record
     */
    @GetMapping("/by-attendance/{attendanceId}")
    public ResponseEntity<Object> getLocationsByAttendance(
            @PathVariable Long attendanceId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(locationService.getLocationsByAttendance(attendanceId, page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Log location with attendance tracking - collects today's attendance for the user and links location log
     * This endpoint automatically fetches the user's attendance record and associates the location log with it
     */
    @PostMapping("/log-with-attendance")
    @TrackFeature("ATTENDANCE_LOCATION_LOG_WITH_ATTENDANCE")
    public ResponseEntity<GlobalResponse<LocationLogResponse>> logLocationWithAttendance(
            @Valid @RequestBody LocationLogRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<LocationLogResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(locationService.logLocationWithAttendance(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
