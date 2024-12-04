/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SaudaDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.SaudaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/sauda")
public class SaudaController {
    @Autowired
    private SaudaService saudaService;

    @PostMapping("/create")
    public ResponseEntity<Object> createSauda(@RequestBody SaudaDTO saudaDTO) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("Sauda created successfully");
        response.setData(saudaService.createSauda(saudaDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getAllSauda() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Sauda fetched successfully");
        response.setData(saudaService.getAllSauda());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get/{saudaId}")
    public ResponseEntity<Object> getBySaudaId(@PathVariable String saudaId) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Sauda fetched successfully");
        response.setData(saudaService.getBySaudaId(saudaId));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Object> deleteSauda(@PathVariable Long id) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Sauda deleted successfully");
        response.setData(saudaService.deleteSauda(id));
        return ResponseEntity.ok(response);
    }
}
