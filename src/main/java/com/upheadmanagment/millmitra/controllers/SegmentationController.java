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
import com.upheadmanagment.millmitra.service.SegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/Segmentation")
@Tag(name = "Segmentation APIs")
public class SegmentationController {

    @Autowired
    SegmentationService segmentationService;

    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All Segmentations
    @GetMapping("/getAll")
    public ResponseEntity<GlobalResponse<Map<String, Object>>> getAllSegmentations(@RequestParam(defaultValue = "0", required = false) int page,
                                                                                   @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        Map<String, Object> segmentationsResponse = segmentationService.getSegmentation(page, size);
        GlobalResponse<Map<String, Object>> response = new GlobalResponse<>();
        response.setData(segmentationsResponse);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return  new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PostMapping("/createSegmentation")
    public ResponseEntity<GlobalResponse<Object>> createSegmentation(@RequestBody SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(segmentationService.createSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @DeleteMapping("/deleteSegmentation")
    public ResponseEntity<GlobalResponse<Object>> deleteSegmentation(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(segmentationService.deleteSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // 4. Edit Segmentation
    @PutMapping("/editSegmentation")
    public ResponseEntity<GlobalResponse<Object>> editSegmentationById(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(segmentationService.updateSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
