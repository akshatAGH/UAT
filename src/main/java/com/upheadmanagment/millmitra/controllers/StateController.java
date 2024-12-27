/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;


import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.StateService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/state")
@Tag(name = "State APIs")
public class StateController {

    @Autowired
    StateService stateService;
    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All States
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllStates( @RequestParam(defaultValue = "0", required = false) int page,
                                                                             @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        Map<String, Object> statesResponse = stateService.getAllStates(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(statesResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);

    }

    @PostMapping("/createState")
    public ResponseEntity<GlobalResponse<Object>> createState(@RequestBody StateDTO stateDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.createState(stateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    @DeleteMapping("/deleteState")
    public ResponseEntity<GlobalResponse<Object>> deleteState(@RequestParam(name = "id",required = true) Long id) throws EntityNotFoundException, InvalidArgumentException{
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.deleteState(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // 4. Edit State
    @PutMapping("/editState")
    public ResponseEntity<GlobalResponse<Object>> editStateById(@RequestBody StateDTO stateDTO) throws EntityNotFoundException, InvalidArgumentException{
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stateService.editState(stateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
