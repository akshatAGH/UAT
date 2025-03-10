/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.AdditionalExpensesService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/additional-expenses")
@Tag(name = "Additional Expenses APIs")
public class AdditionalExpensesController {

    @Autowired
    private AdditionalExpensesService additionalExpensesService;

    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<Object> getAdditionalExpenses() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAdditionalExpenses());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllAdditionalExpenses() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAllAdditionalExpenses());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-hindi")
    public ResponseEntity<Object> getAllAdditionalExpensesWithHindi() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAllAdditionalExpensesHindi());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-regionId")
    public ResponseEntity<Object> getAdditionalExpensesByStateId(@RequestParam(name = "regionId") Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAdditionalExpensesBaseOnRegion(regionId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/getById")
    public ResponseEntity<Object> getAdditionalExpensesById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getById(id));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createAdditionalExpenses(@RequestBody @Valid AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(additionalExpensesService.createAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateAdditionalExpenses(@RequestBody AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.updateAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update-all")
    public ResponseEntity<Object> updateAllAdditionalExpenses(@RequestBody List<AdditionalExpensesDTO> additionalExpensesDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.updateGroupAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteAdditionalExpenses(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.deleteAdditionalExpenses(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

}
