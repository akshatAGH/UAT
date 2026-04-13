/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.MillDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/Mill")
public class MillController {

    @Autowired
    MillService millService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all mills.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all mills
     * @implNote This endpoint fetches all mills from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/Mill/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllMill() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(millService.getMill());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all mills with pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of mills
     * @implNote This endpoint fetches all mills with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/Mill/get-all-mill?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-mill") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllMill(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                             @RequestParam(name = "size", defaultValue = "10", required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(millService.getMillSpecificBackend(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new mill.
     *
     * @param millDTO the DTO containing details for the mill to be created
     * @return ResponseEntity containing a GlobalResponse with the created mill details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the creation of a new mill record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/Mill/createMill}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/createMill")
    @TrackFeature("MILL_CREATE") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<Object>> createMill(@RequestBody @Valid MillDTO millDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.createMill(millDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    /**
     * Retrieves a mill by its ID.
     *
     * @param id the ID of the mill to be retrieved
     * @return ResponseEntity containing a GlobalResponse with the mill details
     * @throws EntityNotFoundException if the mill with the specified ID is not found
     * @implNote This endpoint fetches a mill record based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/Mill/getMillById?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/deleteMill")
    public ResponseEntity<GlobalResponse<Object>> deleteMill(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.deleteMill(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Edits an existing mill by its ID.
     *
     * @param millDTO the DTO containing details for the mill to be edited
     * @return ResponseEntity containing a GlobalResponse with the updated mill details
     * @throws EntityNotFoundException if the mill with the specified ID is not found
     * @implNote This endpoint allows the editing of an existing mill record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/Mill/editMill}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/editMill")
    @TrackFeature("MILL_EDIT") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<Object>> editMillById(@RequestBody MillDTO millDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(millService.updateMill(millDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
