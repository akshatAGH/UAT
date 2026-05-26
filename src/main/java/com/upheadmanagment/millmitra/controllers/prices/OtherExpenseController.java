/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.OtherExpenseDTO;
import com.upheadmanagment.millmitra.enums.sales.MillType;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.OtherExpenseService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/other-expense")
public class OtherExpenseController {

    @Autowired
    private OtherExpenseService otherExpenseService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Get all expenses grouped by chakki/non-chakki.
     * Returns response matching the image format with two tables.
     */
    @GetMapping("/get-grouped") // TODO : ADMIN USE
    public ResponseEntity<Object> getGrouped(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.getAllGrouped(millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get non-chakki expenses (left table in the image).
     */
    @GetMapping("/get-non-chakki")
    public ResponseEntity<Object> getNonChakki(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.getByChakki(MillType.FLOUR_MILL, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get chakki expenses (right table in the image).
     */
    @GetMapping("/get-chakki")
    public ResponseEntity<Object> getChakki(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.getByChakki(MillType.PESA_MILL, millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get all expenses.
     * Optional query params: millId, from-date, to-date (ISO date-time, e.g. 2026-04-01T00:00:00)
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAll(
            @RequestParam(required = false) Long millId,
            @RequestParam(name = "from-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(name = "to-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        LocalDateTime from = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime to = toDate != null ? toDate.atTime(23, 59, 59) : null;
        response.setData(otherExpenseService.getAll(millId, from, to));
        return ResponseEntity.ok(response);
    }

    /**
     * Get expense by ID.
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.getById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Create a new expense.
     */
    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody @Valid OtherExpenseDTO dto)
            throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.create(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update an expense.
     */
    @PutMapping("/update")
    @TrackFeature("OTHER_EXPENSE_UPDATE")
    public ResponseEntity<Object> update(@RequestBody OtherExpenseDTO dto)
            throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.update(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * Batch create/update expenses.
     */
    @PostMapping("/batch-save")
    public ResponseEntity<Object> batchSave(@RequestBody List<OtherExpenseDTO> expenses) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.batchSave(expenses));
        return ResponseEntity.ok(response);
    }

    /**
     * Batch update expenses (only updates existing items, requires ID).
     */
    @PutMapping("/batch-update") // TODO : ADMIN USE
    @TrackFeature("OTHER_EXPENSE_BATCH_UPDATE")
    public ResponseEntity<Object> batchUpdate(@RequestBody List<OtherExpenseDTO> expenses) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.batchUpdate(expenses));
        return ResponseEntity.ok(response);
    }

    /**
     * Delete an expense.
     */
    @DeleteMapping("/delete")
    @TrackFeature("OTHER_EXPENSE_DELETE")
    public ResponseEntity<Object> delete(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(otherExpenseService.delete(id));
        return ResponseEntity.ok(response);
    }
}

