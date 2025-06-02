/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.TemporaryLeaderDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.TemporaryLeaderService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/temporary-leader")
public class TemporaryLeaderController {

    private static final String successMessage = "global.success.message";

    @Autowired
    private TemporaryLeaderService temporaryLeaderService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create TemporaryLeader.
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
     * Fetch all TemporaryLeaders.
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
     * Delete TemporaryLeader.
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
