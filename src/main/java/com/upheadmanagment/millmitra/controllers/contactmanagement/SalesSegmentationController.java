/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.SegmentationDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/sales-Segmentation")
public class SalesSegmentationController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;

    @Autowired
    private MassagesUtil massagesUtil;

    // 1. Get All Segmentations

    /**
     * Retrieves all segmentations with optional pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 0, which retrieves all record)
     * @return ResponseEntity containing a GlobalResponse with the list of segmentations
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all segmentation information, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-Segmentation/getAll?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllSegmentations(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                                      @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                                      @RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllSegmentation(search));
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getSegmentation(page, size, search));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves segmentation information by ID.
     *
     * @param id the ID of the segmentation to retrieve
     * @return ResponseEntity containing a GlobalResponse with the segmentation details
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no segmentation is found with the given ID
     * @implNote This endpoint fetches segmentation information by its ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-Segmentation/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getSegmentationById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.segmentGetById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation to be created
     * @return ResponseEntity containing a GlobalResponse with the created segmentation details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the creation of a new segmentation.
     * @apiNote {@code POST /api/v1/mill-mitra/sales-Segmentation/createSegmentation}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/createSegmentation")
    public ResponseEntity<GlobalResponse<Object>> createSegmentation(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.createSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Deletes a segmentation by its ID.
     *
     * @param id the ID of the segmentation to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if no segmentation is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the deletion of a segmentation from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/sales-Segmentation/deleteSegmentation?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/deleteSegmentation")
    public ResponseEntity<GlobalResponse<Object>> deleteSegmentation(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.deleteSegmentation(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Edits an existing segmentation by its ID.
     *
     * @param segmentationDTO the DTO containing updated details for the segmentation
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation details
     * @throws EntityNotFoundException  if no segmentation is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the update of an existing segmentation in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-Segmentation/editSegmentation}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/editSegmentation")
    public ResponseEntity<GlobalResponse<Object>> editSegmentationById(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.updateSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Adds brokers and parties to a segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation to which brokers and parties will be added
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no segmentation is found with the given ID
     * @implNote This endpoint allows adding brokers and parties to an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-Segmentation/add-brokers-parties}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/add-brokers-parties")
    public ResponseEntity<GlobalResponse<Object>> addBrokersAndParties(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.addIdsInSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Removes brokers and parties from a segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation from which brokers and parties will be removed
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation details
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if no segmentation is found with the given ID
     * @implNote This endpoint allows removing brokers and parties from an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-Segmentation/remove-broker-party}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/remove-broker-party") // TODO: APP USE
    public ResponseEntity<GlobalResponse<Object>> removeBrokerAndParty(@RequestBody @Valid SegmentationDTO segmentationDTO) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(salesBrokerCustomerAndSegmentationService.removeIdFromSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all segments with provided broker and party IDs.
     *
     * @param brokerId the ID of the broker (optional)
     * @param partyId  the ID of the party (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of segments
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all segments based on provided broker and party IDs.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-Segmentation/getAll-Segmentention-With-Povided-Id-status}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/getAll-Segmentention-With-Povided-Id-status")
    public ResponseEntity<Object> getAllSegmentsWithStatus(
            @RequestParam(value = "brokerIds", required = false) Long brokerId,
            @RequestParam(value = "partyIds", required = false) Long partyId) throws InvalidArgumentException {

        GlobalResponse<List<SegmentationDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.getAllSegmentsWithStatus(brokerId, partyId));
        return ResponseEntity.ok(response);
    }

}
