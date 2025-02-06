/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InventoryRequestDTO;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.InventoryActionService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/inventory-actions")
@Tag(name = "Inventory Action APIs")
public class InventoryActionController {
    @Autowired
    private InventoryActionService inventoryActionService;
    @Autowired
    private MassagesUtil massagesUtil;
    private static final String successMessage = "global.success.message";

    @PostMapping("/raise-request")
    public ResponseEntity<Object> createInventoryRequest(@RequestBody List<InventoryRequestDTO> inventoryRequestDTO,
                                                         @RequestParam(name = "mills") List<Long> mills,
                                                         @RequestParam(name = "urgent") boolean urgent,
                                                         @RequestParam(name = "purpose") String purpose) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryRequest(inventoryRequestDTO, InventoryEnums.ApprovalStatus.PENDING, mills, urgent, purpose));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PostMapping("/create-draft")
    public ResponseEntity<Object> createInventoryDraft(@RequestBody List<InventoryRequestDTO> inventoryRequestDTO,
                                                       @RequestParam(name = "mills") List<Long> mills,
                                                       @RequestParam(name = "urgent") boolean urgent,
                                                       @RequestParam(name = "purpose") String purpose) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryRequest(inventoryRequestDTO, InventoryEnums.ApprovalStatus.DRAFT, mills, urgent, purpose));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }


    @PostMapping("/process-draft")
    public ResponseEntity<Object> processDraft(@RequestBody List<InventoryRequestDTO> inventoryRequestDTO,
                                               @RequestParam(name = "requisitionID") String requisitionID,
                                               @RequestParam(name = "mills") List<Long> mills,
                                               @RequestParam(name = "urgent") boolean urgent,
                                               @RequestParam(name = "purpose") String purpose) throws InvalidArgumentException {
        inventoryActionService.processDraft(inventoryRequestDTO, requisitionID, mills, urgent, purpose);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getLogsGroupedByDate(@RequestParam(name = "requestDate",required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDate(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-delivered")
    public ResponseEntity<Object> getLogsGroupedByDateAccept(@RequestParam(name = "requestDate",required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateAccept(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-dept-head")
    public ResponseEntity<Object> getLogsGroupedByDateSaleHead(@RequestParam(name = "requestDate",required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateSH_Approve(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-pending")
    public ResponseEntity<Object> getLogsGroupedByDatePending(@RequestParam(name = "requestDate",required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDatePending(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/approve-store-head")
    public ResponseEntity<Object> approveStoreHead(@RequestParam(name = "requisitionID") String requisitionID) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.approveByStoreHead(requisitionID));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/approve-dept-head")
    public ResponseEntity<Object> approveDeptHead(@RequestParam(name = "requisitionID") String requisitionID) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.approveByDeptHead(requisitionID));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/edit-by-request")
    public ResponseEntity<Object> editByRequest(@RequestBody List<InventoryRequestDTO> inventoryRequestDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.editByRequest(inventoryRequestDTO));
        return ResponseEntity.ok(response);
    }
}
