/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.goal_planning.MonthlyGoalService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * MonthlyGoalController - Controller for managing monthly goals.
 *
 * @author SUNIT MAL
 * @since 12-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/monthly-goals")
@RequiredArgsConstructor
public class MonthlyGoalController implements BaseController {

    private final MonthlyGoalService monthlyGoalService;
    private final MassagesUtil massagesUtil;

    /**
     * getAllMonthlyGoals - Retrieves all monthly goals with pagination and optional filters.
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllMonthlyGoals(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long salesExecutiveId,
            @RequestParam(required = false) Integer monthOfYear,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Boolean read) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.getAllMonthlyGoals(page, size, salesExecutiveId, monthOfYear, year, read));
        return ResponseEntity.ok(response);
    }


    /**
     * getAllMonthlyGoalsByParty - Retrieves all monthly goals by party with pagination and optional filters.
     */
    @GetMapping("/get-all-by-party")
    public ResponseEntity<Object> getAllMonthlyGoalsByParty(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long partyId,
            @RequestParam(required = false) Integer monthOfYear,
            @RequestParam(required = false) Integer year) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.getAllMonthlyGoalsByParty(page, size, partyId, monthOfYear, year));
        return ResponseEntity.ok(response);
    }

    /**
     * getAllMonthlyGoalsByProduct - Retrieves all monthly goals by product with pagination and optional filters.
     */
    @GetMapping("/get-all-by-product")
    public ResponseEntity<Object> getAllMonthlyGoalsByProduct(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long productBagMappingId,
            @RequestParam(required = false) Integer monthOfYear,
            @RequestParam(required = false) Integer year) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.getAllMonthlyGoalsByProduct(page, size, productBagMappingId, monthOfYear, year));
        return ResponseEntity.ok(response);
    }

    /**
     * getMonthlyGoalById - Retrieves a monthly goal by ID.
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<GlobalResponse<MonthlyGoalResponse>> getMonthlyGoalById(@PathVariable Long id) throws AppException {
        GlobalResponse<MonthlyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.getMonthlyGoalById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * createMonthlyGoal - Creates a new monthly goal.
     */
    @PostMapping("/create")
    @TrackFeature("MONTHLY_GOAL_CREATE")
    public ResponseEntity<GlobalResponse<MonthlyGoalResponse>> createMonthlyGoal(@RequestBody MonthlyGoalRequest request) {
        GlobalResponse<MonthlyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.createMonthlyGoal(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * updateMonthlyGoal - Batch updates monthly goals.
     * If id is null, creates a new entry (only one target per sales executive per month).
     * If id is provided, updates the existing entry.
     * Skips any item that causes an error without reverting others.
     */
    @PutMapping("/update")
    @TrackFeature("MONTHLY_GOAL_BATCH_UPDATE")
    public ResponseEntity<GlobalResponse<List<MonthlyGoalResponse>>> updateMonthlyGoal(@RequestBody List<MonthlyGoalRequest> requests) {
        GlobalResponse<List<MonthlyGoalResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.updateMonthlyGoal(requests));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteMonthlyGoal - Soft deletes a monthly goal by ID.
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<MonthlyGoalResponse>> deleteMonthlyGoal(@RequestParam Long id) throws AppException {
        GlobalResponse<MonthlyGoalResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.deleteMonthlyGoal(id));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("delete-by-product-wise-id")
    public ResponseEntity<Object> deleteMonthlyGoalByProductWiseId(@RequestParam Long id) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalService.deleteMonthlyGoalProductBase(id));
        return ResponseEntity.ok(response);
    }
}
