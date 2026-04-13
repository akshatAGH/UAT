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
import com.upheadmanagment.millmitra.service.contactmanagement.BrokerPartyAndSegmentationService;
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
@RequestMapping(BaseController.BASE_URL + "/Segmentation")
public class SegmentationController {

    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all segmentations with pagination support.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of items per page (default is 0, which retrieves all items)
     * @return ResponseEntity containing a GlobalResponse with the list of segmentations
     * @implNote This endpoint fetches all segmentations, optionally paginated.
     * @apiNote {@code GET /api/v1/mill-mitra/Segmentation/getAll?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllSegmentations(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                                      @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                                      @RequestParam(name = "search", required = false) String search) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        if (size == 0)
            response.setData(brokerPartyAndSegmentationService.getAllSegmentation(search));
        else
            response.setData(brokerPartyAndSegmentationService.getSegmentation(page, size, search));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a segmentation by its ID.
     *
     * @param id the ID of the segmentation to retrieve
     * @return ResponseEntity containing a GlobalResponse with the segmentation data
     * @throws EntityNotFoundException if no segmentation is found for the given ID
     * @implNote This endpoint fetches segmentation details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/Segmentation/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-by-id")// TODO: APP USE
    public ResponseEntity<Object> getSegmentationById(@RequestParam(name = "id") Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.segmentGetById(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new segmentation.
     *
     * @param segmentationDTO the DTO containing segmentation details
     * @return ResponseEntity containing a GlobalResponse with the created segmentation data
     * @throws AppException if an error occurs during segmentation creation
     * @implNote This endpoint allows creation of a new segmentation.
     * @apiNote {@code POST /api/v1/mill-mitra/Segmentation/createSegmentation}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/createSegmentation")
    public ResponseEntity<GlobalResponse<Object>> createSegmentation(@RequestBody @Valid SegmentationDTO segmentationDTO) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.createSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Deletes a segmentation by its ID.
     *
     * @param id the ID of the segmentation to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if no segmentation is found for the given ID
     * @implNote This endpoint allows deletion of a segmentation based on its ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/Segmentation/deleteSegmentation?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/deleteSegmentation") // TODO: APP USE
    public ResponseEntity<GlobalResponse<Object>> deleteSegmentation(@RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.deleteSegmentation(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing segmentation.
     *
     * @param segmentationDTO the DTO containing updated segmentation details
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation data
     * @throws EntityNotFoundException if no segmentation is found for the given ID
     * @implNote This endpoint allows updating an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/Segmentation/editSegmentation}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/editSegmentation")
    public ResponseEntity<GlobalResponse<Object>> editSegmentationById(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.updateSegmentation(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Adds brokers and parties to a segmentation.
     *
     * @param segmentationDTO the DTO containing segmentation details with broker and party IDs
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation data
     * @throws EntityNotFoundException if the provided broker or party IDs do not exist
     * @implNote This endpoint allows adding brokers and parties to an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/Segmentation/add-brokers-parties}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/add-brokers-parties")
    public ResponseEntity<GlobalResponse<Object>> addBrokersAndParties(@RequestBody @Valid SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.addIdsInSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Removes brokers and parties from a segmentation.
     *
     * @param segmentationDTO the DTO containing segmentation details with broker and party IDs to be removed
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation data
     * @throws EntityNotFoundException if the provided broker or party IDs do not exist in the segmentation
     * @implNote This endpoint allows removing brokers and parties from an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/Segmentation/remove-broker-party}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/remove-broker-party") // TODO: APP USE
    public ResponseEntity<GlobalResponse<Object>> removeBrokerAndParty(@RequestBody @Valid SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(brokerPartyAndSegmentationService.removeIdFromSegment(segmentationDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all segments with provided broker and party IDs.
     *
     * @param brokerId the ID of the broker (optional)
     * @param partyId  the ID of the party (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of segmentations
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint fetches all segments based on provided broker and party IDs.
     * @apiNote {@code GET /api/v1/mill-mitra/Segmentation/getAll-Segmentention-With-Povided-Id-status?brokerIds={brokerId}&partyIds={partyId}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/getAll-Segmentention-With-Povided-Id-status")
    public ResponseEntity<Object> getAllSegmentsWithStatus(
            @RequestParam(value = "brokerIds", required = false) Long brokerId,
            @RequestParam(value = "partyIds", required = false) Long partyId) throws InvalidArgumentException {

        GlobalResponse<List<SegmentationDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(brokerPartyAndSegmentationService.getAllSegmentsWithStatus(brokerId, partyId));
        return ResponseEntity.ok(response);
    }

}
