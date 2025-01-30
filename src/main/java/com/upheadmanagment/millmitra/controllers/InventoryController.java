/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InventoryLogDTO;
import com.upheadmanagment.millmitra.dto.records.GroupedInventoryLogRecord;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.InventoryService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/inventory")
@Tag(name = "Inventory APIs")
public class InventoryController {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private MassagesUtil massagesUtil;

    private static final  String successMessage = "global.success.message";

    @PostMapping("/create")
    public ResponseEntity<Object> createInventoryLog(@RequestBody InventoryLogDTO inventoryLogDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryService.createInventoryLog(inventoryLogDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/approve")
    public ResponseEntity<Object> approveInventoryLog(@RequestParam(name = "groupId") String groupId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.approveInventoryLog(groupId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/reject")
    public ResponseEntity<Object> rejectInventoryLog(@RequestParam(name = "groupId") String groupId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.rejectInventoryLog(groupId));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/grouped")
    public ResponseEntity<Object> getLogsGroupedByDate() throws InvalidArgumentException {
        GlobalResponse<List<GroupedInventoryLogRecord>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getLogsGroupedByDate());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return ResponseEntity.ok(response);
    }
    @GetMapping("/log")
    public ResponseEntity<Object> getLogByDate(
            @RequestParam(name = "date", required = true) LocalDate date
    ) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryService.getLogByDate(date));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return ResponseEntity.ok(response);
    }
}
