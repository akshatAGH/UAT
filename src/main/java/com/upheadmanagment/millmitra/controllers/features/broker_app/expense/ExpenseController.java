/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.expense;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.expense.ExpenseRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseSummary;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.MarketVisitExpenseDTO;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.enums.features.ExpenseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.expense.ExpenseService;
import com.upheadmanagment.millmitra.service.features.broker_app.expense.MarketVisitExpenseService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/expense")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;
    private final MarketVisitExpenseService marketVisitExpenseService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("EXPENSE_CREATE")
    public ResponseEntity<GlobalResponse<ExpenseResponse>> createExpense(@RequestBody ExpenseRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<ExpenseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.createExpense(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("EXPENSE_UPDATE")
    public ResponseEntity<GlobalResponse<ExpenseResponse>> updateExpense(@RequestBody ExpenseRequest request) throws EntityNotFoundException {
        GlobalResponse<ExpenseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.updateExpense(request));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/approve-or-reject")
    @TrackFeature("EXPENSE_APPROVE_REJECT")
    public ResponseEntity<GlobalResponse<ExpenseResponse>> approveOrRejectExpense(
            @RequestParam(name = "expenseId") Long expenseId,
            @RequestParam(name = "status") ExpenseStatus status
    ) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<ExpenseResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.approveOrRejectExpense(expenseId, status));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<List<ExpenseResponse>>> getAllExpenses(
            @RequestParam(name = "expenseStatus", required = false) ExpenseStatus expenseStatus,
            @RequestParam(name = "userId", required = false) Long userId
    ) throws AppException, InvalidArgumentException {
        GlobalResponse<List<ExpenseResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.getAllExpenses(expenseStatus, userId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-summary")
    public ResponseEntity<GlobalResponse<ExpenseSummary>> getExpenseSummary() throws AppException, InvalidArgumentException {
        GlobalResponse<ExpenseSummary> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(expenseService.getExpenseSummary());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/market-visit-expense-summary")
    public ResponseEntity<GlobalResponse<List<MarketVisitExpenseDTO>>> getMarketVisitExpenseSummary(
            @RequestParam Long salesPersonId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) throws EntityNotFoundException {

        GlobalResponse<List<MarketVisitExpenseDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(marketVisitExpenseService.getMarketVisitExpenseSummary(salesPersonId, from, to));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

}
