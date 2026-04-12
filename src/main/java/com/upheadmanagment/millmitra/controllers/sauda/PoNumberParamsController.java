/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PoNumberParamsDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.sales.PoNumberParamsService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * PoNumberParamsController – Admin endpoints for managing Purchase Order Number format settings.
 *
 * <ul>
 *   <li>POST   {@code /api/v1/mill-mitra/poNumberParams/create}</li>
 *   <li>GET    {@code /api/v1/mill-mitra/poNumberParams/getAll}</li>
 *   <li>PUT    {@code /api/v1/mill-mitra/poNumberParams/update}</li>
 *   <li>DELETE {@code /api/v1/mill-mitra/poNumberParams/delete?id=}</li>
 * </ul>
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/poNumberParams")
@RequiredArgsConstructor
public class PoNumberParamsController implements BaseController {

    private final PoNumberParamsService poNumberParamsService;
    private final MassagesUtil massagesUtil;

    /**
     * Creates a new PO number parameters record.
     *
     * @param dto the settings DTO
     * @return created record
     * @apiNote {@code POST /api/v1/mill-mitra/poNumberParams/create}
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createPoNumberParams(@RequestBody @Valid PoNumberParamsDTO dto)
            throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(poNumberParamsService.createPoNumberParams(dto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all PO number parameter records.
     *
     * @return list of records
     * @apiNote {@code GET /api/v1/mill-mitra/poNumberParams/getAll}
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllPoNumberParams() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(poNumberParamsService.getAllPoNumberParams());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing PO number parameters record.
     *
     * @param dto updated settings DTO (id required)
     * @return updated record
     * @apiNote {@code PUT /api/v1/mill-mitra/poNumberParams/update}
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updatePoNumberParams(@RequestBody @Valid PoNumberParamsDTO dto)
            throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(poNumberParamsService.updatePoNumberParams(dto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Soft-deletes a PO number parameters record.
     *
     * @param id the record ID
     * @return success response
     * @apiNote {@code DELETE /api/v1/mill-mitra/poNumberParams/delete?id=}
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deletePoNumberParams(@RequestParam(name = "id") Long id)
            throws EntityNotFoundException {
        poNumberParamsService.deletePoNumberParams(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}

