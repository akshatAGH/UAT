/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.QualityCardViewDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.setting.purchase.QualityCardViewService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * QualityCardViewController - CRUD endpoints for QualityCardView.
 * <p>
 * Base URL: {@code /api/v1/mill-mitra/quality-card-view}
 *
 * @author SUNIT MAL
 * @since 16-04-26
 */
@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/quality-card-view")
@RequiredArgsConstructor
public class QualityCardViewController implements BaseController {

    private final QualityCardViewService qualityCardViewService;
    private final MassagesUtil massagesUtil;

    /**
     * GET /api/v1/mill-mitra/quality-card-view
     * <p>
     * Retrieves all non-deleted QualityCardView entries.
     */
    @GetMapping
    public ResponseEntity<Object> getAll() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCardViewService.getAll());
        return ResponseEntity.ok(response);
    }

    /**
     * POST /api/v1/mill-mitra/quality-card-view
     * <p>
     * Creates a new QualityCardView entry.
     *
     * @param dto request body containing {@code viewElement}
     */
    @PostMapping
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> create(@RequestBody QualityCardViewDTO dto) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCardViewService.create(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * PUT /api/v1/mill-mitra/quality-card-view
     * <p>
     * Updates an existing QualityCardView entry. The request body must include {@code id}.
     *
     * @param dto request body with {@code id} and fields to update
     */
    @PutMapping
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> update(@RequestBody QualityCardViewDTO dto) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(qualityCardViewService.update(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * DELETE /api/v1/mill-mitra/quality-card-view/{id}
     * <p>
     * Soft-deletes a QualityCardView entry by id.
     *
     * @param id the id of the record to delete
     */
    @DeleteMapping("/{id}")
    @HasRole({"ADMIN"})
    public ResponseEntity<Object> delete(@PathVariable Long id) throws EntityNotFoundException {
        qualityCardViewService.delete(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.delete.success.message", null));
        return ResponseEntity.ok(response);
    }
}

