/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */
package com.upheadmanagment.millmitra.controllers.features.broker_app.re_assign;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.re_assign.VisitRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.UserVisitResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.VisitResponse;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.re_assign.VisitService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Controller for managing Visit entities.
 * Provides endpoints to create, update, retrieve, and delete Visit records.
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/visit")
@RequiredArgsConstructor
public class VisitController {

    private final VisitService visitService;
    private final MassagesUtil massagesUtil;

    @PostMapping("/create")
    @TrackFeature("VISIT_CREATE")
    public ResponseEntity<GlobalResponse<VisitResponse>> createVisit(@RequestBody VisitRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.createVisit(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/sales-head/create")
    @TrackFeature("VISIT_SALES_HEAD_CREATE")
    public ResponseEntity<GlobalResponse<VisitResponse>> createHeadVisit(@RequestBody VisitRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.createVisitViaSealsHead(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/update")
    @TrackFeature("VISIT_UPDATE")
    public ResponseEntity<GlobalResponse<VisitResponse>> updateVisit(@RequestBody VisitRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.updateVisit(request));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-id")
    public ResponseEntity<GlobalResponse<VisitResponse>> getVisitById(@RequestParam Long id) throws AppException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.getVisitById(id));
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<GlobalResponse<VisitResponse>> deleteVisit(@RequestParam Long id) throws AppException, InvalidArgumentException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.deleteVisit(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllVisits(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate visitDate,
            @RequestParam(required = false) List<String> statuses,
            @RequestParam(required = false) Long millId) throws AppException, InvalidArgumentException, JsonProcessingException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.getAllVisits(page, size, userId, visitDate, statuses, millId));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/geotagging")
    @TrackFeature("VISIT_GEOTAGGING")
    public ResponseEntity<GlobalResponse<VisitResponse>> addGeotag(@RequestBody VisitRequest request) throws AppException, InvalidArgumentException {
        GlobalResponse<VisitResponse> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.addGeotag(request));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/grouped-by-user")
    public ResponseEntity<GlobalResponse<List<UserVisitResponse>>> getVisitsByUserGrouped(@RequestParam(required = false) Long millId) throws AppException, JsonProcessingException {
        GlobalResponse<List<UserVisitResponse>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.getVisitsByUserGrouped(millId));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/visit-conv-stats")
    public ResponseEntity<GlobalResponse<Object>> getVisitConversionStats(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate visitDate,
            @RequestParam(required = false) Long millId) throws AppException, JsonProcessingException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(visitService.getVisitConversionStats(userId, visitDate, millId));
        return ResponseEntity.ok(response);
    }

}

