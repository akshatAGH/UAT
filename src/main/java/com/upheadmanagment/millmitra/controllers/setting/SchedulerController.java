/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.SchedulerDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.setting.schedule.SchedulerService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/scheduler")
public class SchedulerController {

    @Autowired
    private SchedulerService schedulerService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a SchedulerDTO by the specified ID.
     *
     * @param id the ID of the scheduler to fetch
     * @return ResponseEntity containing a GlobalResponse with the SchedulerDTO data
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no scheduler is found for the given ID
     * @implNote This endpoint fetches scheduler details based on ID.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.getScheduler(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a list of SchedulerDTOs by the specified user ID.
     *
     * @param userId the ID of the user to fetch schedulers for
     * @return ResponseEntity containing a GlobalResponse with the list of SchedulerDTOs
     * @throws InvalidArgumentException if the provided user ID is invalid
     * @implNote This endpoint fetches schedulers based on user ID.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler/get-by-user-id?userId={userId}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-by-user-id")
    public ResponseEntity<Object> getByUserId(@RequestParam(name = "userId") Long userId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.getSchedulerByUserId(userId));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all schedulers.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all schedulers
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all schedulers from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler/get-all}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAll() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.getScheduler());
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new scheduler.
     *
     * @param object the DTO containing scheduler details
     * @return ResponseEntity containing a GlobalResponse with the created scheduler details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new scheduler in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/scheduler/create}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/create")
    @TrackFeature("SCHEDULER_CREATE")
    public ResponseEntity<Object> create(@RequestBody SchedulerDTO object) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.createScheduler(object));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing scheduler.
     *
     * @param object the DTO containing updated scheduler details
     * @return ResponseEntity containing a GlobalResponse with the updated scheduler details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no scheduler is found for the given ID
     * @implNote This endpoint allows updating an existing scheduler.
     * @apiNote {@code PUT /api/v1/mill-mitra/scheduler/update}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/update")
    @TrackFeature("SCHEDULER_UPDATE")
    public ResponseEntity<Object> update(@RequestBody @Valid SchedulerDTO object) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.updateScheduler(object));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a scheduler by ID.
     *
     * @param id the ID of the scheduler to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no scheduler is found for the given ID
     * @implNote This endpoint allows the deletion of a scheduler by its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/scheduler/delete?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> delete(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(schedulerService.deleteScheduler(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Sends automated product details.
     *
     * @return ResponseEntity containing a GlobalResponse with the status of the operation
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint triggers the sending of automated product details.
     * @apiNote {@code GET /api/v1/mill-mitra/scheduler/automated-product-details}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/automated-product-details")
    public ResponseEntity<Object> getAutomatedProductDetails() throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        schedulerService.sendProductionEntryNotification();
        response.setData("Automated product details sent successfully");
        return ResponseEntity.ok(response);
    }
}
