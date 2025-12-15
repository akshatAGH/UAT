/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.TemporaryLeaderDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.tally.TemporaryLeaderService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/temporary-leader")
public class TemporaryLeaderController {

    private static final String successMessage = "global.success.message";

    @Autowired
    private TemporaryLeaderService temporaryLeaderService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create TemporaryLeader.
     *
     * @param temporaryLeaderDTO the DTO containing details of the temporary leader to be created
     * @return ResponseEntity containing a GlobalResponse with the created TemporaryLeaderDTO details
     * @implNote This endpoint allows the creation of a new temporary leader.
     * @apiNote {@code POST /api/v1/mill-mitra/temporary-leader/create}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException if an application-specific error occurs
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createTemporaryLeader(@RequestBody TemporaryLeaderDTO temporaryLeaderDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(temporaryLeaderService.createTemporaryLeader(temporaryLeaderDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update TemporaryLeader.
     *
     * @param temporaryLeaderDTO the DTO containing details of the temporary leader to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated TemporaryLeaderDTO details
     * @implNote This endpoint allows the update of an existing temporary leader.
     * @apiNote {@code PUT /api/v1/mill-mitra/temporary-leader/update}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws EntityNotFoundException if the temporary leader to be updated is not found
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateTemporaryLeader(@RequestBody TemporaryLeaderDTO temporaryLeaderDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(temporaryLeaderService.updateTemporaryLeader(temporaryLeaderDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all TemporaryLeaders.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all temporary leaders
     * @implNote This endpoint fetches all temporary leaders.
     * @apiNote {@code GET /api/v1/mill-mitra/temporary-leader/get}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllTemporaryLeader() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(temporaryLeaderService.getAllTemporaryLeader());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Delete TemporaryLeader by ID.
     *
     * @param id the ID of the temporary leader to be deleted
     * @return ResponseEntity containing a GlobalResponse with the status of the deletion
     * @implNote This endpoint allows the deletion of a temporary leader by its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/temporary-leader/delete}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException if no temporary leader is found for the given ID
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteTemporaryLeader(@Valid @RequestParam(name = "id", required = true) Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(temporaryLeaderService.deleteTemporaryLeader(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
