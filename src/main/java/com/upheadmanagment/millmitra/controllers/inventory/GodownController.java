/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.GodownDTO;
import com.upheadmanagment.millmitra.service.inventory.GodownService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/inventory/godown")
public class GodownController {

    private static final String successMessage = "global.success.message";

    @Autowired
    private GodownService godownService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new godown record.
     *
     * @param godownDTO the godown data transfer object containing details for the godown to be created
     * @return ResponseEntity containing a GlobalResponse with the created godown details
     * @implNote This endpoint allows the creation of a new godown record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/godown/create}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createGodown(@RequestBody GodownDTO godownDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(godownService.createGodown(godownDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Creates a batch of godown records.
     *
     * @param godownDTOs the list of godown data transfer objects containing details for the godowns to be created
     * @return ResponseEntity containing a GlobalResponse with the created godowns details
     * @implNote This endpoint allows the creation of multiple godown records in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/godown/create-batch}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @PostMapping("/create-batch") // TODO : ADMIN USE
    public ResponseEntity<Object> createGodownBatch(@RequestBody List<GodownDTO> godownDTOs) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(godownService.createBatchGodown(godownDTOs));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all godown records with optional pagination and search functionality.
     *
     * @param count  the number of records to retrieve (default is 0, which means no limit)
     * @param search the search term to filter godown records (default is an empty string)
     * @return ResponseEntity containing a GlobalResponse with the list of godown records
     * @implNote This endpoint retrieves all godown records, allowing for pagination and search.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/godown/all?count={count}&search={search}}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @GetMapping("/all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAllGodown(
            @RequestParam(value = "count", required = false, defaultValue = "0") int count,
            @RequestParam(value = "search", required = false, defaultValue = "") String search
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.getAllGodown(count, search));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all active godown records.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of active godown records
     * @implNote This endpoint retrieves only active godown records.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/godown/active}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @GetMapping("/active")
    public ResponseEntity<Object> getAllActiveGodowns() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.getAllActiveGodown());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a godown record by its ID.
     *
     * @param id the godown ID
     * @return ResponseEntity containing a GlobalResponse with the godown details
     * @implNote This endpoint retrieves a specific godown record by its ID.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/godown/{id}}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @GetMapping("/{id}")
    public ResponseEntity<Object> getGodownById(@PathVariable Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.getGodownById(id));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves a godown record by its code.
     *
     * @param code the godown code
     * @return ResponseEntity containing a GlobalResponse with the godown details
     * @implNote This endpoint retrieves a specific godown record by its code.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/godown/code/{code}}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<Object> getGodownByCode(@PathVariable String code) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.getGodownByCode(code));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing godown record.
     *
     * @param id        the godown ID to update
     * @param godownDTO the updated godown details
     * @return ResponseEntity containing a GlobalResponse with the updated godown details
     * @implNote This endpoint allows full update of a godown record.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory/godown/update/{id}}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @PutMapping("/update/{id}") // TODO : ADMIN USE
    public ResponseEntity<Object> updateGodown(
            @PathVariable Long id,
            @RequestBody GodownDTO godownDTO
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.updateGodown(id, godownDTO));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Soft deletes a godown record.
     *
     * @param id the godown ID to delete
     * @return ResponseEntity containing a GlobalResponse with success message
     * @implNote This endpoint performs a soft delete on a godown record.
     * @apiNote {@code DELETE /api/v1/mill-mitra/inventory/godown/delete/{id}}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @DeleteMapping("/delete/{id}") // TODO : ADMIN USE
    public ResponseEntity<Object> deleteGodown(@PathVariable Long id) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        godownService.deleteGodown(id);
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Toggles the active status of a godown.
     *
     * @param id       the godown ID
     * @param isActive the active status to set
     * @return ResponseEntity containing a GlobalResponse with the updated godown details
     * @implNote This endpoint toggles the active status of a godown.
     * @apiNote {@code PATCH /api/v1/mill-mitra/inventory/godown/{id}/toggle-status}
     * @author GitHub Copilot
     * @since 26-12-2025
     */
    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<Object> toggleGodownStatus(
            @PathVariable Long id,
            @RequestParam(value = "isActive") Boolean isActive
    ) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(godownService.toggleGodownStatus(id, isActive));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}

