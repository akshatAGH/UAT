/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.FreightDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.FreightService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/freight")
public class FreightController {

    @Autowired
    private FreightService freightService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves a list of freight record.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of freight record
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint retrieves all freight record.
     * @apiNote {@code GET /api/v1/mill-mitra/freight/get}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get") // TODO: APP USE
    public ResponseEntity<Object> getFreight() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(freightService.getFreight());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves a formatted list of freight record.
     *
     * @return ResponseEntity containing a GlobalResponse with the formatted list of freight record
     * @implNote This endpoint retrieves all freight record in a formatted manner.
     * @apiNote {@code GET /api/v1/mill-mitra/freight/get-formatted}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @GetMapping("/get-formatted") // TODO: APP USE
    public ResponseEntity<Object> getFreightFormat(@RequestParam(name = "search", required = false) String search) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(freightService.getFreightWithFormat(search));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new freight record.
     *
     * @param freightDTO the FreightDTO object containing the details of the freight to be created
     * @return ResponseEntity containing a GlobalResponse with the created freight record
     * @throws EntityNotFoundException  if no entity is found for the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new freight record.
     * @apiNote {@code POST /api/v1/mill-mitra/freight/create}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createFreight(@RequestBody @Valid FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(freightService.createFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing freight record.
     *
     * @param freightDTO the FreightDTO object containing the updated details
     * @return ResponseEntity containing a GlobalResponse with the updated freight record
     * @throws EntityNotFoundException  if no freight record is found for the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows updating an existing freight record.
     * @apiNote {@code PUT /api/v1/mill-mitra/freight/update}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PutMapping("/update")
    @TrackFeature("FREIGHT_UPDATE")
    public ResponseEntity<Object> updateFreight(@RequestBody FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.updateFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates multiple freight record in bulk.
     *
     * @param freightDTO List of FreightDTO objects to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated freight record
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows bulk updating of freight record.
     * @apiNote {@code PUT /api/v1/mill-mitra/freight/update-all}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @PutMapping("/update-all") // TODO: APP USE
    @TrackFeature("FREIGHT_BULK_UPDATE")
    public ResponseEntity<Object> updateBulkFreight(@RequestBody List<FreightDTO> freightDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.bulkUpdateFreight(freightDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a freight record by its ID.
     *
     * @param id the ID of the freight record to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if no freight record is found for the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the deletion of a freight record based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/freight/delete?id={id}}
     * @author SUNIT MAL
     * @since 24-10-23
     */
    @DeleteMapping("/delete")
    @TrackFeature("FREIGHT_DELETE")
    public ResponseEntity<Object> deleteFreight(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(freightService.deleteFreight(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
