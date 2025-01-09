/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SegmentationDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/sales-Segmentation")
@Tag(name = "Sales Segmentation APIs")
public class SalesSegmentationController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;

    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All Segmentations
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllSegmentations(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                                      @RequestParam(name = "size", defaultValue = "0", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllSegmentation());
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getSegmentation(page, size));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getSegmentationById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.segmentGetById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/createSegmentation")
    public ResponseEntity<GlobalResponse<Object>> createSegmentation(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.createSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @DeleteMapping("/deleteSegmentation")
    public ResponseEntity<GlobalResponse<Object>> deleteSegmentation(@RequestParam(name = "id",required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.deleteSegmentation(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // 4. Edit Segmentation
    @PutMapping("/editSegmentation")
    public ResponseEntity<GlobalResponse<Object>> editSegmentationById(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.updateSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/add-brokers-parties")
    public ResponseEntity<GlobalResponse<Object>> addBrokersAndParties(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.addIdsInSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/remove-broker-party")
    public ResponseEntity<GlobalResponse<Object>> removeBrokerAndParty(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.removeIdFromSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }



    @GetMapping("/getAll-Segmentention-With-Povided-Id-status")
    public ResponseEntity<Object> getAllSegmentsWithStatus(
            @RequestParam(value = "brokerIds", required = false) Long brokerId,
            @RequestParam(value = "partyIds", required = false) Long partyId) throws InvalidArgumentException {

        GlobalResponse<List<SegmentationDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAllSegmentsWithStatus(brokerId, partyId));
        return ResponseEntity.ok(response);
    }

}
