/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InwardWeightDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.InwardWeightService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/inbounding-weights")
public class InwardWeightController {
    @Autowired
    private InwardWeightService inwardWeightService;
    @Autowired
    private MassagesUtil massagesUtil;

    // Create InwardWeight ---------------------------------------'
    @PostMapping("/create")
    public ResponseEntity<Object> createInwardWeight(
            @RequestBody @Valid InwardWeightDTO inwardWeightDTO
            ) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inwardWeightService.createShipmentWeight(
                inwardWeightDTO
        ));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }


    // Get All InwardWeights ---------------------------------------
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllInwardWeights() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.getAllShipmentWeights());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    // Update InwardWeight ---------------------------------------
    @PutMapping("/update")
    public ResponseEntity<Object> updateInwardWeight(
            @RequestBody @Valid InwardWeightDTO inwardWeightDTO
    ) throws InvalidArgumentException, AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.updateShipmentWeight(
                inwardWeightDTO
        ));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    // Delete InwardWeight ---------------------------------------
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteInwardWeight(
            @RequestBody @Valid InwardWeightDTO inwardWeightDTO
    ) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inwardWeightService.deleteShipmentWeightData(
                inwardWeightDTO
        ));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
