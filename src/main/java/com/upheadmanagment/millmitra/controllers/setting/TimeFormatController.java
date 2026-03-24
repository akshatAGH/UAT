/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.production.TimeFormatDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.production.TimeFormatService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/timeformat")
public class TimeFormatController {

    @Autowired
    private TimeFormatService timeFormatService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a paginated list of all time formats.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of time formats
     * @implNote This endpoint fetches all time formats with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/timeformat/getAll?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllTimeFormats(@RequestParam(defaultValue = "0", required = false) int page,
                                                    @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(timeFormatService.getAllTimeFormats(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new time format in the system.
     *
     * @param timeFormatDTO the DTO containing details of the time format to be created
     * @return ResponseEntity containing a GlobalResponse with the created TimeFormatDTO details
     * @implNote This endpoint allows the creation of a new time format.
     * @apiNote {@code POST /api/v1/mill-mitra/timeformat/createTimeFormat}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @PostMapping("/createTimeFormat")
    public ResponseEntity<GlobalResponse<Object>> createTimeFormat(@RequestBody TimeFormatDTO timeFormatDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(timeFormatService.createTimeFormat(timeFormatDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Deletes a time format by its ID.
     *
     * @param id the ID of the time format to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @implNote This endpoint allows the deletion of a time format by its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/timeformat/deleteTimeFormat?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws EntityNotFoundException if the time format to be deleted is not found
     * @throws InvalidArgumentException if the provided ID is invalid
     */
    @DeleteMapping("/deleteTimeFormat")
    public ResponseEntity<GlobalResponse<Object>> deleteTimeFormat(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        log.info("TimeFormat id: {}", id);
        response.setData(timeFormatService.deleteTimeFormat(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing time format.
     *
     * @param timeFormatDTO the DTO containing details of the time format to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated TimeFormatDTO details
     * @implNote This endpoint allows the update of an existing time format.
     * @apiNote {@code PUT /api/v1/mill-mitra/timeformat/editTimeFormat}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws EntityNotFoundException if the time format to be updated is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @PutMapping("/editTimeFormat")
    @TrackFeature("TIME_FORMAT_EDIT")
    public ResponseEntity<GlobalResponse<Object>> editTimeFormatById(@RequestBody TimeFormatDTO timeFormatDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(timeFormatService.editTimeFormat(timeFormatDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
