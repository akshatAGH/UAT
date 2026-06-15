/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.dispatch;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DispatchDeliveryDTO;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.LinkChallanDispatchRequest;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.dispatch.DispatchDeliveryService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.format.annotation.DateTimeFormat;


@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/dispatchDeliveryService")
public class DispatchServiceController {

    private static final String successMessage = "global.success.message";
    @Autowired
    private DispatchDeliveryService dispatchDeliveryService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create a new DispatchDelivery.
     *
     * @param dispatchDeliveryDTO the DTO containing details for the new DispatchDelivery
     * @return ResponseEntity with status success and created DispatchDeliveryDTO
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the creation of a new DispatchDelivery record.
     * @apiNote {@code POST /api/v1/mill-mitra/dispatchDeliveryService/create}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/create") // TODO: APP USE
    @TrackFeature("DISPATCH_DELIVERY_CREATE")
    public ResponseEntity<Object> createDispatchDelivery(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.createDispatchDelivery(dispatchDeliveryDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries.
     * Supports single-date query via {@code date} param, or a date-range query via {@code from-date} + {@code to-date}.
     *
     * @param date     a specific date (optional; ignored when from-date/to-date are supplied)
     * @param fromDate start of date range (optional)
     * @param toDate   end of date range (optional)
     * @return ResponseEntity with status success and list of DispatchDeliveryDTOs
     * @implNote This endpoint retrieves all DispatchDelivery record.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatchDeliveryService/get-dispatch-report}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-dispatch-report")
    @TrackFeature("DISPATCH_DELIVERY_REPORT")
    public ResponseEntity<Object> getAllDispatchDelivery(
            @RequestParam(value = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime date,
            @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fromDate,
            @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime toDate
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (Objects.nonNull(fromDate) && Objects.nonNull(toDate)) {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(fromDate, toDate, false, null));
        } else {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(date, null));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries filtered by mill.
     *
     * @return ResponseEntity with status success and list of DispatchDeliveryDTOs filtered by mill
     * @implNote This endpoint retrieves all DispatchDelivery record filtered by mill.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatchDeliveryService/get}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllDispatchDeliveryByMill(
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getAllDispatchDeliveriesFilteredMIll());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch all DispatchDeliveries by date or date range.
     *
     * @param date     the specific date to filter by (optional)
     * @param fromDate the start date of the range (optional)
     * @param toDate   the end date of the range (optional)
     * @return ResponseEntity with status success and list of DispatchDeliveryDTOs filtered by date or date range
     * @implNote This endpoint retrieves all DispatchDelivery record filtered by date or date range.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatchDeliveryService/getByDate}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/getByDate") // TODO: APP USE
    public ResponseEntity<Object> getAllDispatchDeliveryByDate(
            @RequestParam(value = "date", required = false) LocalDateTime date,
            @RequestParam(value = "from-date", required = false) LocalDateTime fromDate,
            @RequestParam(value = "to-date", required = false) LocalDateTime toDate
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (Objects.nonNull(date)) {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(date, null));
        } else {
            response.setData(dispatchDeliveryService.getAllDispatchDeliveriesByDate(fromDate, toDate, false, null));
        }
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Fetch a DispatchDelivery by its ID.
     *
     * @param id the ID of the DispatchDelivery to be fetched
     * @return ResponseEntity with status success and the requested DispatchDeliveryDTO
     * @implNote This endpoint retrieves a DispatchDelivery record by its ID.
     * @apiNote {@code GET /api/v1/mill-mitra/dispatchDeliveryService/get/{id}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get/{id}")
    public ResponseEntity<Object> getDispatchDeliveryById(@PathVariable Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.getDispatchDeliveryById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update an existing DispatchDelivery.
     *
     * @param dispatchDeliveryDTO the DTO containing updated details for the DispatchDelivery
     * @return ResponseEntity with status success and updated DispatchDeliveryDTO
     * @throws EntityNotFoundException if the DispatchDelivery to be updated does not exist
     * @implNote This endpoint allows updating an existing DispatchDelivery record.
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatchDeliveryService/update}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PutMapping("/update")
    @TrackFeature("DISPATCH_DELIVERY_UPDATE")
    public ResponseEntity<Object> updateDispatchDelivery(@RequestBody DispatchDeliveryDTO dispatchDeliveryDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.updateDispatchReport(dispatchDeliveryDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Batch update DispatchDeliveries.
     *
     * @param dispatchDeliveryDTOs the list of DispatchDeliveryDTOs to be updated
     * @return ResponseEntity with status success and the updated list of DispatchDeliveryDTOs
     * @throws EntityNotFoundException if any of the provided DispatchDeliveryDTOs do not exist
     * @implNote This endpoint allows batch updating of DispatchDelivery record.
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatchDeliveryService/batch-update}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PutMapping("/batch-update")
    @TrackFeature("DISPATCH_DELIVERY_BATCH_UPDATE")
    public ResponseEntity<Object> batchUpdateDispatchDelivery(@RequestBody List<DispatchDeliveryDTO> dispatchDeliveryDTOs) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.batchUpdateDispatchReport(dispatchDeliveryDTOs));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/information-update") // TODO: APP USE
    @TrackFeature("DISPATCH_DELIVERY_INFORMATION_UPDATE")
    public ResponseEntity<Object> batchUpdateDispatchDeliveryByMill(@RequestBody DeliveryLogDTO deliveryLogDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.dispatchUpdate(deliveryLogDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Manually link an existing challan with an existing dispatch.
     *
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatchDeliveryService/link-challan}
     */
    @PutMapping("/link-challan")
    @TrackFeature("DISPATCH_DELIVERY_LINK_CHALLAN")
    public ResponseEntity<Object> linkChallanWithDispatch(@RequestBody LinkChallanDispatchRequest request)
            throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.linkChallanOnDispatchManually(request.getDispatchId(), request.getChallanId()));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Update POD (Proof of Delivery) image URL for a delivery log.
     *
     * @param deliveryLogId the delivery log ID
     * @param podImageUrl the image URL
     * @return ResponseEntity with updated DeliveryLogDTO
     * @throws EntityNotFoundException if delivery log not found
     * @apiNote {@code PUT /api/v1/mill-mitra/dispatchDeliveryService/pod-image}
     */
    @PutMapping("/pod-image") //
    @TrackFeature("POD_IMAGE_UPDATE")
    public ResponseEntity<Object> updatePodImage(
            @RequestParam(value = "delivery_log_id") Long deliveryLogId,
            @RequestParam(value = "pod_image_url") String podImageUrl
    ) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(dispatchDeliveryService.updateDeliveryLogPodImage(deliveryLogId, podImageUrl));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
