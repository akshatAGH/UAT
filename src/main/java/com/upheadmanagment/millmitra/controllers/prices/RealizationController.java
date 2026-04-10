/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.RealizationDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.RealizationService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RealizationController
 *
 * @author SUNIT MAL
 * @since 11-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/realization")
@RequiredArgsConstructor
public class RealizationController {

    private final RealizationService realizationService;
    private final MassagesUtil massagesUtil;

    /**
     * Get all realizations grouped by mill type.
     */
    @GetMapping("/get-grouped") // TODO : ADMIN USE
    public ResponseEntity<Object> getGrouped(@RequestParam(required = false) Long millId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(realizationService.getAllGrouped(millId));
        return ResponseEntity.ok(response);
    }

    /**
     * Get realization by ID.
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(realizationService.getById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Create a new realization.
     */
    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody @Valid RealizationDTO dto)
            throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(realizationService.create(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update a realization.
     */
    @PutMapping("/update")
    public ResponseEntity<Object> update(@RequestBody RealizationDTO dto)
            throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(realizationService.update(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * Batch update realizations.
     */
    @PutMapping("/batch-update")
    public ResponseEntity<Object> batchUpdate(@RequestBody List<RealizationDTO> dtos) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(realizationService.batchUpdate(dtos));
        return ResponseEntity.ok(response);
    }

    /**
     * Delete a realization (soft delete).
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> delete(@RequestParam Long id) throws EntityNotFoundException {
        realizationService.delete(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.delete.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Sync realizations for a specific mill.
     * This endpoint triggers recalculation of REALIZATION_FROM_TRADING and REALIZATION_FROM_MOISTURE_GAIN
     * values based on current data from dependent tables (ExMillPrice, DailyWheatPrice, OtherExpense).
     *
     * @param millId The mill ID for which to sync realizations.
     * @return Success response.
     */
    @PostMapping("/sync") // TODO : ADMIN USE
    public ResponseEntity<Object> syncRealizations(@RequestParam Long millId) {
        realizationService.syncRealizationsForMill(millId);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Sync all realizations across all mills.
     * This endpoint triggers recalculation of all realization values for all mills.
     *
     * @return Success response.
     */
    @PostMapping("/sync-all")
    @TrackFeature("REALIZATION_SYNC_ALL")
    public ResponseEntity<Object> syncAllRealizations() {
        realizationService.syncAllRealizations();
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}

