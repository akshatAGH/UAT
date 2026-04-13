/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;


import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.UnloadingReportDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inward.UnloadingReportService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/UnloadingReport")
public class UnloadingReportController {

    @Autowired
    UnloadingReportService unloadingReportService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a paginated list of all unloading reports.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of unloading reports
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     * @implNote This endpoint fetches all unloading reports with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/UnloadingReport/getAll?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllUnloadingReports(@RequestParam(defaultValue = "0", required = false) int page,
                                                         @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(unloadingReportService.getUnloadingReports(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new unloading report.
     *
     * @param unloadingReportDTO the DTO containing details of the unloading report to be created
     * @return ResponseEntity containing a GlobalResponse with the created UnloadingReportDTO details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the creation of a new unloading report.
     * @apiNote {@code POST /api/v1/mill-mitra/UnloadingReport/createUnloadingReport}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/createUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> createUnloadingReport(@RequestBody UnloadingReportDTO unloadingReportDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.createUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    /**
     * Deletes an unloading report by its ID.
     *
     * @param id the ID of the unloading report to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if the unloading report to be deleted is not found
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint allows the deletion of an existing unloading report.
     * @apiNote {@code DELETE /api/v1/mill-mitra/UnloadingReport/deleteUnloadingReport?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/deleteUnloadingReport")
    public ResponseEntity<GlobalResponse<Object>> deleteUnloadingReport(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.deleteUnloadingReport(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing unloading report by its ID.
     *
     * @param unloadingReportDTO the DTO containing details of the unloading report to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated UnloadingReportDTO details
     * @throws EntityNotFoundException if the unloading report to be updated is not found
     * @throws JsonProcessingException if there is an error processing JSON data
     * @implNote This endpoint allows the update of an existing unloading report.
     * @apiNote {@code PUT /api/v1/mill-mitra/UnloadingReport/editUnloadingReport}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/editUnloadingReport") // TODO: APP USE
    @TrackFeature("INWARD_BAG_UPDATE")
    public ResponseEntity<GlobalResponse<Object>> editUnloadingReportById(@RequestBody UnloadingReportDTO unloadingReportDTO) throws EntityNotFoundException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(unloadingReportService.updateUnloadingReport(unloadingReportDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
