/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */


package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.SchedulerPropertiesDTO;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.service.setting.schedule.SchedulerPropertiesService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/scheduler-properties")
public class SchedulerPropertiesController {
    @Autowired
    private SchedulerPropertiesService schedulerPropertiesService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a SchedulerPropertiesDTO by the specified ID.
     *
     * @param id the ID of the scheduler properties to fetch
     * @return ResponseEntity containing a GlobalResponse with the SchedulerPropertiesDTO data
     * @implNote This endpoint fetches scheduler properties details based on ID.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler-properties/get?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws AppException if an error occurs while fetching the data
     */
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

    /**
     * Retrieves all scheduler properties.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all scheduler properties
     * @implNote This endpoint fetches all scheduler properties.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler-properties/get-all}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws AppException if an error occurs while fetching the data
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllSchedulerProperties() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.getAll());
        return ResponseEntity.ok(response);
    }

    /**
     * Updates the scheduler properties.
     *
     * @param schedulerProperties the DTO containing updated scheduler properties
     * @return ResponseEntity containing a GlobalResponse with the updated scheduler properties
     * @implNote This endpoint allows updating existing scheduler properties.
     * @apiNote {@code PUT /api/v1/mill-mitra/scheduler-properties/update}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws AppException if an error occurs while updating the data
     */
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

    /**
     * Creates new scheduler properties.
     *
     * @param schedulerProperties the DTO containing new scheduler properties
     * @return ResponseEntity containing a GlobalResponse with the created scheduler properties
     * @implNote This endpoint allows creating new scheduler properties.
     * @apiNote {@code POST /api/v1/mill-mitra/scheduler-properties/create}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws AppException if an error occurs while creating the data
     */
    @PostMapping("/create")
    @TrackFeature("SCHEDULER_PROPERTIES_CREATE")
    public ResponseEntity<Object> createSchedulerProperties(
            @RequestBody SchedulerPropertiesDTO schedulerProperties
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerPropertiesService.create(schedulerProperties));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves scheduler properties by the specified property name.
     *
     * @param propertyName the name of the scheduler property to fetch
     * @return ResponseEntity containing a GlobalResponse with the scheduler property data
     * @implNote This endpoint fetches scheduler properties based on the specified property name.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler-properties/get-by-property-name?propertyName={propertyName}}
     * @author SUNIT MAL
     * @since 24-06-25
     * @throws AppException if an error occurs while fetching the data
     */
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
