/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */


package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.SchedulerPropertiesDTO;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.SchedulerPropertiesService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/scheduler-properties")
@Tag(name = "Scheduler Properties", description = "Scheduler Properties API")
public class SchedulerPropertiesController {
    @Autowired
    private SchedulerPropertiesService schedulerPropertiesService;

    @Autowired
    private MassagesUtil massagesUtil;

    @GetMapping("/get")
    public ResponseEntity<Object> getAdditionalExpenses(
            @RequestParam(value = "id") Long id
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.getById(id));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllSchedulerProperties() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.getAll());
        return ResponseEntity.ok(response);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updateSchedulerProperties(
            @RequestBody SchedulerPropertiesDTO schedulerProperties
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.update(schedulerProperties));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/create")
    public ResponseEntity<Object> createSchedulerProperties(
            @RequestBody SchedulerPropertiesDTO schedulerProperties
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.create(schedulerProperties));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/get-by-property-name")
    public ResponseEntity<Object> getByPropertyName(
            @RequestParam(value = "propertyName") SchedulerPropertyEnum propertyName
    ) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.getByProperty(propertyName));
        return ResponseEntity.ok(response);
    }


}
