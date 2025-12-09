/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.other;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.service.setting.schedule.DynamicSchedulerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/scheduler-manager")
public class DynamicSchedulerController {

    @Autowired
    private DynamicSchedulerService schedulerService;

    /**
     * Get All Dynamic Scheduler Status
     *
     * @return ResponseEntity with status OK and data containing all scheduler statuses
     * @implNote This endpoint retrieves the status of all dynamic schedulers.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler-manager/get-all}
     * @author SUNIT MAL
     * @since 24-10-23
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
     * Start Dynamic Scheduler
     *
     * @param schedulerName the name of the scheduler to start
     * @return ResponseEntity with status OK and a success message
     * @implNote This endpoint starts a specified dynamic scheduler.
     * @apiNote {@code PUT /api/v1/mill-mitra/scheduler-manager/run?schedulerName={schedulerName}}
     * @author SUNIT MAL
     * @since 24-10-23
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
     *
     * @param schedulerName the name of the scheduler to stop
     * @return ResponseEntity with status OK and a success message
     * @implNote This endpoint stops a specified dynamic scheduler.
     * @apiNote {@code PUT /api/v1/mill-mitra/scheduler-manager/stop?schedulerName={schedulerName}}
     * @author SUNIT MAL
     * @since 24-10-23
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
