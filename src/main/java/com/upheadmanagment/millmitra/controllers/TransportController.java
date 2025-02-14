/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SegmentationDTO;
import com.upheadmanagment.millmitra.dto.TransporterDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.TransportSaudaListAction;
import com.upheadmanagment.millmitra.service.TransportService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/transport")
@Tag(name = "Transport APIs")
public class TransportController {

    @Autowired
    private TransportService transportService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private TransportSaudaListAction transportSaudaListAction;

    @GetMapping("/global/get-all")
    public ResponseEntity<Object> getTransportAndSegmentation(@RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getAllTransportAndSegmentation(regionId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get")
    public ResponseEntity<Object> getTransporters(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                                  @RequestParam(name = "size", defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getAllTransporters(page, size));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getTransportById(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getTransportById(id));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createTransport(@RequestBody @Valid TransporterDTO transporterDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(transportService.createTransporter(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteTransport(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.deleteTransport(id));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateTransport(@RequestBody TransporterDTO transporterDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.updateTransport(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }


    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody TransporterDTO transporterDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.addTransportsInSegments(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-segmentation")
    public ResponseEntity<Object> getSegmentation(@RequestParam(name = "page", defaultValue = "0") int page,
                                                  @RequestParam(name = "size", defaultValue = "10") int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getSegmentation(page, size));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/segment-get-by-id")
    public ResponseEntity<Object> segmentGetById(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.segmentGetById(id));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create-segmentation")
    public ResponseEntity<Object> createSegmentation(@RequestBody @Valid SegmentationDTO segmentationDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(transportService.createSegmentation(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update-segmentation")
    public ResponseEntity<Object> updateSegmentation(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.updateSegmentation(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete-segmentation")
    public ResponseEntity<Object> deleteSegmentation(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.deleteSegmentation(id));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/add-ids-in-segment")
    public ResponseEntity<Object> addIdsInSegment(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.addIdsInSegment(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @PutMapping("/remove-id-from-segment")
    public ResponseEntity<Object> removeIdFromSegment(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.removeIdFromSegment(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all-merchant-details")
    public ResponseEntity<Object> getAllMerchantDetails(@RequestParam(name = "transporterRequestId") Long transporterRequestId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportSaudaListAction.getTransporterListWithAction(transporterRequestId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-all-merchant-sms-status")
    public ResponseEntity<Object> getAllMerchantDetailsWithSMS(@RequestParam(name = "transporterRequestId") Long transporterRequestId,
                                                               @RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportSaudaListAction.getTransportersListWithMassageStatus(transporterRequestId, regionId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
