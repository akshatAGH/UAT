/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InventoryRequestResponseDTO;
import com.upheadmanagment.millmitra.dto.records.InventoryRequestBody;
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

@RestController
@RequestMapping("/api/v1/mill-mitra/inventory-actions")
@Tag(name = "Inventory Action APIs")
public class InventoryActionController {
    private static final String successMessage = "global.success.message";
    @Autowired
    private InventoryActionService inventoryActionService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/raise-request")
    public ResponseEntity<Object> createInventoryRequest(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryRequest(requestBody.inventoryRequestDTO(), InventoryEnums.ApprovalStatus.PENDING, requestBody.mills(), requestBody.urgent(), requestBody.purpose()));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update-request")
    public ResponseEntity<Object> inventoryConsumptionRequest(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryActionService.inventoryConsumptionRequest(requestBody.inventoryRequestDTO(),requestBody.purpose(),requestBody.employeeName(),requestBody.department()));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/create-draft")
    public ResponseEntity<Object> createInventoryDraft(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryDraft(requestBody.inventoryRequestDTO(), requestBody.requisitionID(), requestBody.mills(), requestBody.urgent(), requestBody.purpose()));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }


    @PostMapping("/process-draft")
    public ResponseEntity<Object> processDraft(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        inventoryActionService.processDraft(requestBody.inventoryRequestDTO(), requestBody.requisitionID(), requestBody.mills(), requestBody.urgent(), requestBody.purpose());
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getLogsGroupedByDate(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDate(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-from-end-date")
    public ResponseEntity<Object> getLogsGroupedByDateEnd(  @RequestParam(name = "requestDate", required = false) LocalDateTime requestDate,
                                                            @RequestParam(name = "toDate", required = false) LocalDateTime toDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryReportByDateAccept(requestDate,toDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-receive-goods")
    public ResponseEntity<Object> getReceiveGoodsByDate() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryReceiveGoodsResponseByDate());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-delivered")
    public ResponseEntity<Object> getLogsGroupedByDateAccept(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateAccept(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-dept-head")
    public ResponseEntity<Object> getLogsGroupedByDateSaleHead(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateSH_Approve(requestDate));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-pending")
    public ResponseEntity<Object> getLogsGroupedByDatePending(@RequestParam(name = "requestDate", required = false) LocalDateTime requestDate) throws InvalidArgumentException {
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

    @PutMapping("/edit-delivery")
    public ResponseEntity<Object> editDelivery(@RequestBody InventoryRequestResponseDTO inventoryRequestResponseDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.updateDelivery(inventoryRequestResponseDTO, inventoryRequestResponseDTO.getRequestStatus()));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-user-information")
    public ResponseEntity<Object> getUserInformation() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getUserInformation());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/edit-by-request")
    public ResponseEntity<Object> editByRequest(@RequestBody InventoryRequestResponseDTO inventoryRequestResponseDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.editByRequest(inventoryRequestResponseDTO.getInventoryList(), inventoryRequestResponseDTO.getRequisitionID(), inventoryRequestResponseDTO.getRequestStatus()));
        return ResponseEntity.ok(response);
    }
}
