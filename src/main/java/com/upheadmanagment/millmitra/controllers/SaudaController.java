/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SaudaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/mill-mitra/sauda")
@Tag(name = "Sauda APIs")
public class SaudaController {
    @Autowired
    private SaudaService saudaService;

    @PostMapping("/create")
    public ResponseEntity<Object> createSauda(@RequestBody SaudaBookDTO saudaBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("Sauda created successfully");
        response.setData(saudaService.createSauda(saudaBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

//    @GetMapping("/get")
//    public ResponseEntity<Object> getAllSauda() throws AppException {
//        GlobalResponse<Object> response = new GlobalResponse<>();
//        response.setStatus(HttpStatus.OK.value());
//        response.setMessage("Sauda fetched successfully");
//        response.setData(saudaService.getAllSauda());
//        return ResponseEntity.ok(response);
//    }

    @GetMapping("/get")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllSauda(@RequestParam(defaultValue = "0", required = false) int page,
                                                                           @RequestParam(defaultValue = "10", required = false) int size) throws AppException {
        Map<String, Object> saudaResponse = saudaService.getAllSauda(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(saudaResponse);
        response.setMessage("Sauda fetched successfully");
        response.setStatus(HttpStatus.OK.value());
        return ResponseEntity.ok(response);
    }


    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Object> deleteSauda(@PathVariable Long id) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Sauda deleted successfully");
        response.setData(saudaService.deleteSauda(id));
        return ResponseEntity.ok(response);
    }

    /* CallBack URL ( WEBHOOK) */
    @PostMapping("/make-a-request")
    public ResponseEntity<Object> makeARequest(@RequestBody SaudaResponseDTO saudaResponseDTO) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Request made successfully");
        response.setData(saudaService.makeRequest(saudaResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @HasRole({"PURCHASE_EXECUTIVE", "ADMIN"})
    @GetMapping("/get-all-requests")
    public ResponseEntity<Object> getAllRequests(@RequestParam(name = "bhaav-id") Long bhaavId) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Requests fetched successfully");
        response.setData(saudaService.getAllRequest(bhaavId));
        return ResponseEntity.ok(response);
    }

    @HasRole({"PURCHASE_EXECUTIVE", "ADMIN"})
    @PostMapping("/executive-response")
    public ResponseEntity<Object> executiveResponse(@RequestBody SaudaResponseDTO saudaResponseDTO) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Response process successfully");
        response.setData(saudaService.purchaseExecutiveProcess(saudaResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @HasRole({"PURCHASE_HEAD", "ADMIN"})
    @GetMapping("/get-forwarded-requests")
    public ResponseEntity<Object> getForwardedRequests() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Forwarded requests fetched successfully");
        response.setData(saudaService.getAllForwardRequest());
        return ResponseEntity.ok(response);
    }

    @HasRole({"PURCHASE_HEAD", "ADMIN"})
    @PostMapping("/purchase-head-action")
    public ResponseEntity<Object> purchaseHeadAction(@RequestBody SaudaResponseDTO saudaResponseDTO) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Purchase head action successfully");
        response.setData(saudaService.processForwardRequest(saudaResponseDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
