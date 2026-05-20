/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.production;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.production.RepackagingDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.production.RepackagingService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * RepackagingController
 * Controller for managing repackaging operations of outsourced products
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/repackaging")
public class RepackagingController {
    @Autowired
    private RepackagingService repackagingService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all repackaging records.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all repackaging records
     * @implNote This endpoint fetches all repackaging records for outsourced products.
     * @apiNote {@code GET /api/v1/mill-mitra/repackaging/get-all}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllRepackaging() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.getAllRepackaging());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new repackaging record.
     *
     * @param repackagingDTO the RepackagingDTO containing details for the repackaging operation
     * @return ResponseEntity containing a GlobalResponse with the created repackaging record
     * @throws EntityNotFoundException if the outsource product or target product is not found
     * @implNote This endpoint allows capturing repacked quantity for outsourced products like dalia, pasta, poha
     * @apiNote {@code POST /api/v1/mill-mitra/repackaging/create}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createRepackaging(@RequestBody RepackagingDTO repackagingDTO) throws EntityNotFoundException, com.upheadmanagment.millmitra.exception.InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.createRepackaging(repackagingDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing repackaging record.
     *
     * @param repackagingDTO the RepackagingDTO containing updated details for the repackaging operation
     * @return ResponseEntity containing a GlobalResponse with the updated repackaging record
     * @throws EntityNotFoundException if the repackaging record to be updated is not found
     * @implNote This endpoint allows updating an existing repackaging record.
     * @apiNote {@code PUT /api/v1/mill-mitra/repackaging/update}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateRepackaging(@RequestBody RepackagingDTO repackagingDTO) throws EntityNotFoundException, com.upheadmanagment.millmitra.exception.InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.updateRepackaging(repackagingDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Bulk updates a list of repackaging records.
     *
     * @param repackagingList the list of RepackagingDTO containing details for the repackaging operations to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated repackaging records
     * @implNote This endpoint allows batch updating of multiple repackaging records.
     * @apiNote {@code PUT /api/v1/mill-mitra/repackaging/update-all}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PutMapping("/update-all")
    @TrackFeature("REPACKAGING_BULK_UPDATE")
    public ResponseEntity<Object> updateBulkRepackaging(@RequestBody List<RepackagingDTO> repackagingList) throws com.upheadmanagment.millmitra.exception.InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.bulkUpdateRepackaging(repackagingList));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a repackaging record by its ID.
     *
     * @param requestId the ID of the repackaging record to be retrieved
     * @return ResponseEntity containing a GlobalResponse with the repackaging record details
     * @throws EntityNotFoundException if no repackaging record is found with the given ID
     * @implNote This endpoint fetches a repackaging record based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/repackaging/get-by-id?requestId={requestId}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getRepackagingById(@RequestParam Long requestId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.getRepackagingById(requestId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves repackaging records by outsource product ID.
     *
     * @param productId the ID of the outsource product
     * @return ResponseEntity containing a GlobalResponse with the list of repackaging records
     * @implNote This endpoint fetches all repackaging records for a specific outsource product.
     * @apiNote {@code GET /api/v1/mill-mitra/repackaging/get-by-product?productId={productId}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-by-product")
    public ResponseEntity<Object> getRepackagingByProductId(@RequestParam Long productId) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.getRepackagingByOutsourceProductId(productId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves repackaging records within a date range.
     *
     * @param startDate the start date of the range (ISO format: yyyy-MM-dd'T'HH:mm:ss)
     * @param endDate   the end date of the range (ISO format: yyyy-MM-dd'T'HH:mm:ss)
     * @return ResponseEntity containing a GlobalResponse with the list of repackaging records
     * @implNote This endpoint fetches all repackaging records created within the specified date range.
     * @apiNote {@code GET /api/v1/mill-mitra/repackaging/get-by-date-range?startDate={startDate}&endDate={endDate}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-by-date-range")
    public ResponseEntity<Object> getRepackagingByDateRange(
            @RequestParam(name = "request-date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime requestDate,
            @RequestParam(name = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(name = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {

        if (startDate == null && endDate == null) {
            startDate = requestDate != null ? requestDate.toLocalDate().atStartOfDay() : LocalDateTime.now().minusDays(30);
            endDate = requestDate != null ? requestDate.toLocalDate().atTime(23, 59, 59) : LocalDateTime.now();
        }

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.getRepackagingByDateRange(startDate, endDate));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes a repackaging record by its ID.
     *
     * @param id the ID of the repackaging record to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if no repackaging record is found with the given ID
     * @implNote This endpoint allows the soft deletion of a repackaging record.
     * @apiNote {@code DELETE /api/v1/mill-mitra/repackaging/delete?id={id}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteRepackaging(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(repackagingService.deleteRepackaging(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
