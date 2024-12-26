/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SaudaIdParameterDTO;
import com.upheadmanagment.millmitra.entity.SaudaIdParameter;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SaudaIdParameterService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/saudaIdParameter")
@Tag(name = "Sauda ID Parameter APIs")
public class SaudaIdParameterController {

    @Autowired
    private SaudaIdParameterService saudaIdParameterService;

    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<Object> createSaudaIdParameter(@RequestBody @Valid SaudaIdParameterDTO saudaIdParameterDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(saudaIdParameterService.createSaudaIdParameter(saudaIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllSaudaIdParameters(@RequestParam(defaultValue = "0", required = false) int page,
                                                          @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(saudaIdParameterService.getAllSaudaIdParameters(page,size));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateSaudaIdParameter( @RequestBody @Valid SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(saudaIdParameterService.updateSaudaIdParameter(saudaIdParameterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteSaudaIdParameter( @RequestBody @Valid SaudaIdParameterDTO saudaIdParameterDTO) throws EntityNotFoundException, InvalidArgumentException {
        saudaIdParameterService.deleteSaudaIdParameter(saudaIdParameterDTO);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
