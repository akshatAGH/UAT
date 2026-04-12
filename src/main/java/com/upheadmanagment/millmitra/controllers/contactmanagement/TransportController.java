/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.SegmentationDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.TransporterDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.TransportService;
import com.upheadmanagment.millmitra.service.sauda.transport.TransportSaudaListAction;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/transport")
public class TransportController {

    @Autowired
    private TransportService transportService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private TransportSaudaListAction transportSaudaListAction;

    /**
     * Retrieves all transport and segmentation data.
     *
     * @param regionId the ID of the region (optional)
     * @return ResponseEntity containing a GlobalResponse with the transport and segmentation data
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all transport and segmentation data, optionally filtered by region ID.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/global/get-all}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/global/get-all") // TODO: APP USE
    public ResponseEntity<Object> getTransportAndSegmentation(@RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getAllTransportAndSegmentation(regionId));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a paginated list of all transporters.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of transporters
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     * @implNote This endpoint fetches all transporters with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/get}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getTransporters(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                                  @RequestParam(name = "size", defaultValue = "10", required = false) int size,
                                                  @RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getAllTransporters(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a transport by its ID.
     *
     * @param id the ID of the transport to fetch
     * @return ResponseEntity containing a GlobalResponse with the TransporterDTO data
     * @throws EntityNotFoundException  if no transport is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint fetches transport details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getTransportById(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getTransportById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new transporter.
     *
     * @param transporterDTO the DTO containing details of the transporter to be created
     * @return ResponseEntity containing a GlobalResponse with the created TransporterDTO details
     * @throws AppException             if an error occurs while creating the transporter
     * @throws EntityNotFoundException  if a required entity is not found during creation
     * @throws InvalidArgumentException if the provided transporter details are invalid
     * @implNote This endpoint allows the creation of a new transporter.
     * @apiNote {@code POST /api/v1/mill-mitra/transport/create}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createTransport(@RequestBody @Valid TransporterDTO transporterDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(transportService.createTransporter(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Deletes a transport by its ID.
     *
     * @param id the ID of the transport to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if no transport is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint deletes a transport based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/transport/delete?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteTransport(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.deleteTransport(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates an existing transport.
     *
     * @param transporterDTO the DTO containing updated details of the transport
     * @return ResponseEntity containing a GlobalResponse with the updated TransporterDTO details
     * @throws EntityNotFoundException  if the transport to be updated is not found
     * @throws InvalidArgumentException if the provided transporter details are invalid
     * @implNote This endpoint allows the update of an existing transport.
     * @apiNote {@code PUT /api/v1/mill-mitra/transport/update}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/update") // TODO: APP USE
    public ResponseEntity<Object> updateTransport(@RequestBody TransporterDTO transporterDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.updateTransport(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds transports in segments.
     *
     * @param transporterDTO the DTO containing details of the transporter to be added in segments
     * @return ResponseEntity containing a GlobalResponse with the updated TransporterDTO details
     * @throws EntityNotFoundException  if the transporter to be added is not found
     * @throws InvalidArgumentException if the provided transporter details are invalid
     * @implNote This endpoint allows adding transports in segments.
     * @apiNote {@code PUT /api/v1/mill-mitra/transport/add-in-segment}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody TransporterDTO transporterDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.addTransportsInSegments(transporterDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all segmentations with pagination.
     *
     * @param page the page number to retrieve (default is 0)
     * @param size the number of record per page (default is 10)
     * @return ResponseEntity containing a GlobalResponse with the list of segmentations
     * @throws InvalidArgumentException if the provided pagination parameters are invalid
     * @implNote This endpoint fetches all segmentations with pagination support.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/get-segmentation?page={page}&size={size}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-segmentation")
    public ResponseEntity<Object> getSegmentation(@RequestParam(name = "page", defaultValue = "0") int page,
                                                  @RequestParam(name = "size", defaultValue = "10") int size) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.getSegmentation(page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a segmentation by its ID.
     *
     * @param id the ID of the segmentation to fetch
     * @return ResponseEntity containing a GlobalResponse with the SegmentationDTO data
     * @throws EntityNotFoundException  if no segmentation is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint fetches segmentation details based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/segment-get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/segment-get-by-id") // TODO: APP USE
    public ResponseEntity<Object> segmentGetById(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.segmentGetById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation to be created
     * @return ResponseEntity containing a GlobalResponse with the created SegmentationDTO details
     * @throws AppException             if an error occurs while creating the segmentation
     * @throws InvalidArgumentException if the provided segmentation details are invalid
     * @implNote This endpoint allows the creation of a new segmentation.
     * @apiNote {@code POST /api/v1/mill-mitra/transport/create-segmentation}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PostMapping("/create-segmentation")
    public ResponseEntity<Object> createSegmentation(@RequestBody @Valid SegmentationDTO segmentationDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(transportService.createSegmentation(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing segmentation.
     *
     * @param segmentationDTO the DTO containing updated details of the segmentation
     * @return ResponseEntity containing a GlobalResponse with the updated SegmentationDTO details
     * @throws EntityNotFoundException  if the segmentation to be updated is not found
     * @throws InvalidArgumentException if the provided segmentation details are invalid
     * @implNote This endpoint allows the update of an existing segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/transport/update-segmentation}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/update-segmentation")
    public ResponseEntity<Object> updateSegmentation(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.updateSegmentation(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a segmentation by its ID.
     *
     * @param id the ID of the segmentation to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if no segmentation is found for the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     * @implNote This endpoint deletes a segmentation based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/transport/delete-segmentation?id={id}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @DeleteMapping("/delete-segmentation") // TODO: APP USE
    public ResponseEntity<Object> deleteSegmentation(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportService.deleteSegmentation(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds IDs in a segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation to add IDs
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation data
     * @throws EntityNotFoundException  if the segmentation to add IDs is not found
     * @throws InvalidArgumentException if the provided segmentation details are invalid
     * @implNote This endpoint allows adding IDs in a segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/transport/add-ids-in-segment}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/add-ids-in-segment")
    public ResponseEntity<Object> addIdsInSegment(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.addIdsInSegment(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Removes IDs from a segmentation.
     *
     * @param segmentationDTO the DTO containing details of the segmentation to remove IDs
     * @return ResponseEntity containing a GlobalResponse with the updated segmentation data
     * @throws EntityNotFoundException  if the segmentation to remove IDs is not found
     * @throws InvalidArgumentException if the provided segmentation details are invalid
     * @implNote This endpoint allows removing IDs from a segmentation.
     * @apiNote {@code PUT /api/v1/mill-mitra/transport/remove-id-from-segment}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @PutMapping("/remove-id-from-segment") // TODO: APP USE
    public ResponseEntity<Object> removeIdFromSegment(@RequestBody SegmentationDTO segmentationDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(transportService.removeIdFromSegment(segmentationDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all merchant details for a given transporter request ID.
     *
     * @param transporterRequestId the ID of the transporter request
     * @return ResponseEntity containing a GlobalResponse with the list of merchant details
     * @throws InvalidArgumentException if the provided transporter request ID is invalid
     * @implNote This endpoint fetches all merchant details associated with a specific transporter request.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/get-all-merchant-details?transporterRequestId={transporterRequestId}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-all-merchant-details") // TODO: APP USE
    public ResponseEntity<Object> getAllMerchantDetails(@RequestParam(name = "transporterRequestId") Long transporterRequestId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportSaudaListAction.getTransporterListWithAction(transporterRequestId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all merchant details with SMS status for a given transporter request ID and optional region ID.
     *
     * @param transporterRequestId the ID of the transporter request
     * @param regionId             the ID of the region (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of merchant details with SMS status
     * @throws InvalidArgumentException if the provided transporter request ID is invalid
     * @implNote This endpoint fetches all merchant details associated with a specific transporter request, including SMS status.
     * @apiNote {@code GET /api/v1/mill-mitra/transport/get-all-merchant-sms-status?transporterRequestId={transporterRequestId}&regionId={regionId}}
     * @author SUNIT MAL
     * @since 24-06-25
     */
    @GetMapping("/get-all-merchant-sms-status") // TODO: APP USE
    public ResponseEntity<Object> getAllMerchantDetailsWithSMS(@RequestParam(name = "transporterRequestId") Long transporterRequestId,
                                                               @RequestParam(name = "regionId", required = false) Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(transportSaudaListAction.getTransportersListWithMassageStatus(transporterRequestId, regionId));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

}
