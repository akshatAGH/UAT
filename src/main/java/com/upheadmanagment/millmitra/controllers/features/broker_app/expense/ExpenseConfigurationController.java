/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.expense;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseConfigurationRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseConfigurationResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.expense.ExpenseConfigurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for managing expense configurations.
 * Provides endpoints to create, update, and retrieve expense configurations (rate per KM and daily allowance).
 * Only ADMIN users can create, update, or delete configurations.
 *
 * @author Akshat Garg
 * @since 04-06-26
 */
@RestController
@RequestMapping(BaseController.V2_BASE_URL + "/features/expense-config")
@RequiredArgsConstructor
public class ExpenseConfigurationController implements BaseController {

    private final ExpenseConfigurationService expenseConfigurationService;

    /**
     * Create a new expense configuration for a sales person.
     * Only ADMIN users can perform this action.
     */
    @PostMapping
    @HasRole({"ADMIN"})
    public ResponseEntity<GlobalResponse<ExpenseConfigurationResponse>> createExpenseConfiguration(@RequestBody ExpenseConfigurationRequest request) throws InvalidArgumentException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GlobalResponse.<ExpenseConfigurationResponse>builder()
                        .status(HttpStatus.CREATED.value())
                        .data(expenseConfigurationService.createExpenseConfiguration(request))
                        .message("Expense configuration created successfully.")
                        .build());
    }

    /**
     * Update an existing expense configuration.
     * Only ADMIN users can perform this action.
     */
    @PutMapping
    @HasRole({"ADMIN"})
    public ResponseEntity<GlobalResponse<ExpenseConfigurationResponse>> updateExpenseConfiguration(@RequestBody ExpenseConfigurationRequest request) throws EntityNotFoundException, InvalidArgumentException, AppException {
        return ResponseEntity.ok(GlobalResponse.<ExpenseConfigurationResponse>builder()
                .status(HttpStatus.OK.value())
                .data(expenseConfigurationService.updateExpenseConfiguration(request))
                .message("Expense configuration updated successfully.")
                .build());
    }

    /**
     * Retrieve expense configuration for a specific sales person.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<GlobalResponse<ExpenseConfigurationResponse>> getConfigurationByUserId(@PathVariable Long userId) throws EntityNotFoundException {
        return ResponseEntity.ok(GlobalResponse.<ExpenseConfigurationResponse>builder()
                .status(HttpStatus.OK.value())
                .data(expenseConfigurationService.getConfigurationByUserId(userId))
                .message("Expense configuration retrieved successfully.")
                .build());
    }

    /**
     * Retrieve expense configuration by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<GlobalResponse<ExpenseConfigurationResponse>> getConfigurationById(@PathVariable Long id) throws EntityNotFoundException {
        return ResponseEntity.ok(GlobalResponse.<ExpenseConfigurationResponse>builder()
                .status(HttpStatus.OK.value())
                .data(expenseConfigurationService.getConfigurationById(id))
                .message("Expense configuration retrieved successfully.")
                .build());
    }

    /**
     * Retrieve all active expense configurations.
     */
    @GetMapping
    public ResponseEntity<GlobalResponse<List<ExpenseConfigurationResponse>>> getAllConfigurations() {
        return ResponseEntity.ok(GlobalResponse.<List<ExpenseConfigurationResponse>>builder()
                .status(HttpStatus.OK.value())
                .data(expenseConfigurationService.getAllConfigurations())
                .message("All expense configurations retrieved successfully.")
                .build());
    }

    /**
     * Delete (soft delete) an expense configuration.
     * Only ADMIN users can perform this action.
     */
    @DeleteMapping("/{id}")
    @HasRole({"ADMIN"})
    public ResponseEntity<GlobalResponse<Void>> deleteExpenseConfiguration(@PathVariable Long id) throws EntityNotFoundException, InvalidArgumentException, AppException {
        expenseConfigurationService.deleteExpenseConfiguration(id);
        return ResponseEntity.ok(GlobalResponse.<Void>builder()
                .status(HttpStatus.OK.value())
                .message("Expense configuration deleted successfully.")
                .build());
    }
}

