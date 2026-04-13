/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;


import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.DeliveryDateDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.setting.purchase.DeliveryDateService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/DeliveryDate")
public class DeliveryDateController {

    @Autowired
    DeliveryDateService deliveryDateService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all delivery dates with pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return a ResponseEntity containing a GlobalResponse with the list of delivery dates
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint retrieves all delivery dates with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/DeliveryDate
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/getAll") // TODO : ADMIN USE
    public ResponseEntity<GlobalResponse<Object>> getAllDeliveryDate(@RequestParam(defaultValue = "0", required = false) int page,
                                                                     @RequestParam(defaultValue = "10", required = false) int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.getAllDeliveryDate(page, size));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);

    }

    /**
     * Creates a new delivery date.
     *
     * @param deliveryDateDTO the DTO containing the details of the delivery date to be created
     * @return a ResponseEntity containing a GlobalResponse with the created delivery date
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an error occurs during the creation process
     * @implNote This endpoint allows the creation of a new delivery date.
     * @apiNote {@code POST /api/v1/mill-mitra/DeliveryDate/createDeliveryDate}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/createDeliveryDate")
    @TrackFeature("DELIVERY_DATE_CREATE")
    public ResponseEntity<Object> createDeliveryDate(@RequestBody DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.createDeliveryDate(deliveryDateDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);

    }

    /**
     * Deletes a delivery date by its ID.
     *
     * @param id the ID of the delivery date to be deleted
     * @return a ResponseEntity containing a GlobalResponse with the status of the deletion
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint allows the deletion of a delivery date by its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/DeliveryDate/deleteDeliveryDate?id={id}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @DeleteMapping("/deleteDeliveryDate")
    public ResponseEntity<Object> deleteDeliveryDate(@RequestParam(name = "id", required = true) Long id) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.deleteDeliveryDate(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Edits a delivery date by its ID.
     *
     * @param deliveryDateDTO the DTO containing the updated details of the delivery date
     * @return a ResponseEntity containing a GlobalResponse with the updated delivery date
     * @throws AppException             if an error occurs during the update process
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the editing of a delivery date by its ID.
     * @apiNote {@code PUT /api/v1/mill-mitra/DeliveryDate/editDeliveryDate}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PutMapping("/editDeliveryDate")
    @TrackFeature("DELIVERY_DATE_EDIT")
    public ResponseEntity<Object> editDeliveryDateById(@RequestBody DeliveryDateDTO deliveryDateDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(deliveryDateService.updateDeliveryDate(deliveryDateDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
