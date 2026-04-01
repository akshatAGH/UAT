/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.DailyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.DailyGoalResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.goal_planning.DailyGoalService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * DailyGoalController - Controller for managing daily goals.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/daily-goals")
@RequiredArgsConstructor
public class DailyGoalController implements BaseController {

    private final DailyGoalService dailyGoalService;
    private final MassagesUtil massagesUtil;

    /**
     * getAllDailyGoals - Retrieves all daily goals with pagination and optional filters.
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllDailyGoals(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long salesExecutiveId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate goalDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyGoalService.getAllDailyGoals(page, size, salesExecutiveId, goalDate, startDate, endDate));
        return ResponseEntity.ok(response);
    }

    /**
     * getDailyGoalById - Retrieves a daily goal by ID.
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<GlobalResponse<DailyGoalResponse>> getDailyGoalById(@PathVariable Long id) throws AppException {
        GlobalResponse<DailyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyGoalService.getDailyGoalById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * createDailyGoal - Creates a new daily goal with products.
     */
    @PostMapping("/create")
    @TrackFeature("DAILY_GOAL_CREATE")
    public ResponseEntity<GlobalResponse<DailyGoalResponse>> createDailyGoal(@RequestBody DailyGoalRequest request) {
        GlobalResponse<DailyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyGoalService.createDailyGoal(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * updateDailyGoal - Updates an existing daily goal.
     */
    @PutMapping("/update")
    @TrackFeature("DAILY_GOAL_UPDATE")
    public ResponseEntity<GlobalResponse<DailyGoalResponse>> updateDailyGoal(@RequestBody DailyGoalRequest request) throws AppException {
        GlobalResponse<DailyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyGoalService.updateDailyGoal(request));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteDailyGoal - Soft deletes a daily goal by ID.
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<DailyGoalResponse>> deleteDailyGoal(@RequestParam Long id) throws AppException {
        GlobalResponse<DailyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dailyGoalService.deleteDailyGoal(id));
        return ResponseEntity.ok(response);
    }
}
