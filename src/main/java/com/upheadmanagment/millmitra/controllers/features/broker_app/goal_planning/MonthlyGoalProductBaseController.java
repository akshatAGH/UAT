/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.goal_planning.MonthlyGoalProductBaseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalProductBaseResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.features.broker_app.goal_planning.MonthlyGoalProductBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * MonthlyGoalProductBaseController - Controller for managing monthly goal products.
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/monthly-goal-products")
@RequiredArgsConstructor
public class MonthlyGoalProductBaseController implements BaseController {

    private final MonthlyGoalProductBaseService monthlyGoalProductBaseService;
    private final MassagesUtil massagesUtil;

    /**
     * getAllMonthlyGoalProductsByProduct - Retrieves all monthly goal products by product with pagination and optional filters.
     */
    @GetMapping("/get-all-by-product")
    public ResponseEntity<Object> getAllMonthlyGoalProductsByProduct(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long productBagMappingId,
            @RequestParam(required = false) Integer monthOfYear,
            @RequestParam(required = false) Integer year) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.getAllMonthlyGoalProductsByProduct(page, size, productBagMappingId, monthOfYear, year));
        return ResponseEntity.ok(response);
    }

    /**
     * getMonthlyGoalProductBaseById - Retrieves a monthly goal product by ID.
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<GlobalResponse<MonthlyGoalProductBaseResponse>> getMonthlyGoalProductBaseById(@PathVariable Long id) throws AppException {
        GlobalResponse<MonthlyGoalProductBaseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.getMonthlyGoalProductBaseById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * getAllMonthlyGoalProductsByMonthlyGoal - Retrieves all monthly goal products for a specific monthly goal.
     */
    @GetMapping("/get-by-monthly-goal/{monthlyGoalId}")
    public ResponseEntity<GlobalResponse<List<MonthlyGoalProductBaseResponse>>> getAllMonthlyGoalProductsByMonthlyGoal(@PathVariable Long monthlyGoalId) throws AppException {
        GlobalResponse<List<MonthlyGoalProductBaseResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.getAllMonthlyGoalProductsByMonthlyGoal(monthlyGoalId));
        return ResponseEntity.ok(response);
    }

    /**
     * createMonthlyGoalProductBase - Creates a new monthly goal product.
     */
    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<MonthlyGoalProductBaseResponse>> createMonthlyGoalProductBase(@RequestBody MonthlyGoalProductBaseRequest request) throws AppException {
        GlobalResponse<MonthlyGoalProductBaseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.createMonthlyGoalProductBase(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * updateMonthlyGoalProductBase - Batch updates monthly goal products.
     * If id is null, creates a new entry.
     * If id is provided, updates the existing entry.
     * Skips any item that causes an error without reverting others.
     */
    @PutMapping("/update")
    public ResponseEntity<GlobalResponse<List<MonthlyGoalProductBaseResponse>>> updateMonthlyGoalProductBase(@RequestBody List<MonthlyGoalProductBaseRequest> requests) {
        GlobalResponse<List<MonthlyGoalProductBaseResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.updateMonthlyGoalProductBase(requests));
        return ResponseEntity.ok(response);
    }

    /**
     * deleteMonthlyGoalProductBase - Soft deletes a monthly goal product by ID.
     */
    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<MonthlyGoalProductBaseResponse>> deleteMonthlyGoalProductBase(@RequestParam Long id) throws AppException {
        GlobalResponse<MonthlyGoalProductBaseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(monthlyGoalProductBaseService.deleteMonthlyGoalProductBase(id));
        return ResponseEntity.ok(response);
    }
}

