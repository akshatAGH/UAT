/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.service.DynamicSchedulerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/v1/mill-mitra/scheduler-manager")
@Tag(name = "Scheduler Manager")
public class DynamicSchedulerController {

    @Autowired
    private DynamicSchedulerService schedulerService;

    /**
     * Get All Dynamic Schedulers Status
     */

    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllSchedulerStatus() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Success");
        response.setData(schedulerService.getAllSchedulerStatus());
        return ResponseEntity.ok(response);
    }
    
    /**
     * Update Dynamic Scheduler Status
     */
    @PutMapping("/run")
    public ResponseEntity<Object> startSchedule(@RequestParam(value = "schedulerName") SchedulerPropertyEnum schedulerName) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Success");
        schedulerService.startScheduler(schedulerName);
        return ResponseEntity.ok(response);
    }

    /**
     * Stop Dynamic Scheduler
     */
    @PutMapping("/stop")
    public ResponseEntity<Object> stopSchedule(@RequestParam(value = "schedulerName") SchedulerPropertyEnum schedulerName) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Success");
        schedulerService.stopScheduler(schedulerName);
        return ResponseEntity.ok(response);
    }
}
