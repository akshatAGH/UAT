/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.AdditionalExpensesService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/additional-expenses")
public class AdditionalExpensesController {

    @Autowired
    private AdditionalExpensesService additionalExpensesService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves the additional expenses.
     *
     * @return ResponseEntity containing a GlobalResponse with the additional expenses data
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to get the additional expenses for the mill mitra application.
     * @apiNote {@code GET /api/v1/mill-mitra/additional-expenses/get}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAdditionalExpenses() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAdditionalExpenses());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all additional expenses.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all additional expenses
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to get all additional expenses for the mill mitra application.
     * @apiNote {@code GET /api/v1/mill-mitra/additional-expenses/get-all}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @GetMapping("/get-all") // TODO: APP USE
    public ResponseEntity<Object> getAllAdditionalExpenses() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAllAdditionalExpenses());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all additional expenses with Hindi language support.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all additional expenses in Hindi
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to get all additional expenses for the mill mitra application in Hindi.
     * @apiNote {@code GET /api/v1/mill-mitra/additional-expenses/get-all-hindi}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @GetMapping("/get-all-hindi")  // TODO : ADMIN USE // TODO: APP USE
    public ResponseEntity<Object> getAllAdditionalExpensesWithHindi(@RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAllAdditionalExpensesHindi(search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves additional expenses based on the specified region ID.
     *
     * @param regionId the ID of the region to filter additional expenses
     * @return ResponseEntity containing a GlobalResponse with the additional expenses data for the specified region
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to get additional expenses based on the region ID for the mill mitra application.
     * @apiNote {@code GET /api/v1/mill-mitra/additional-expenses/get-by-regionId?regionId={regionId}}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @GetMapping("/get-by-regionId")
    public ResponseEntity<Object> getAdditionalExpensesByStateId(@RequestParam(name = "regionId") Long regionId) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getAdditionalExpensesBaseOnRegion(regionId));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves additional expenses by their ID.
     *
     * @param id the ID of the additional expenses to retrieve
     * @return ResponseEntity containing a GlobalResponse with the additional expenses data
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @throws EntityNotFoundException  if the additional expenses with the specified ID are not found
     * @implNote This method is used to get additional expenses by their ID for the mill mitra application.
     * @apiNote {@code GET /api/v1/mill-mitra/additional-expenses/getById?id={id}}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @GetMapping("/getById")
    public ResponseEntity<Object> getAdditionalExpensesById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(additionalExpensesService.getById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates new additional expenses.
     *
     * @param additionalExpensesDTO the DTO containing details of the additional expenses to be created
     * @return ResponseEntity containing a GlobalResponse with the created additional expenses data
     * @throws EntityNotFoundException  if the entity related to the additional expenses is not found
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to create new additional expenses for the mill mitra application.
     * @apiNote {@code POST /api/v1/mill-mitra/additional-expenses/create}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createAdditionalExpenses(@RequestBody @Valid AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(additionalExpensesService.createAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates existing additional expenses.
     *
     * @param additionalExpensesDTO the DTO containing details of the additional expenses to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated additional expenses data
     * @throws EntityNotFoundException  if the entity related to the additional expenses is not found
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to update existing additional expenses for the mill mitra application.
     * @apiNote {@code PUT /api/v1/mill-mitra/additional-expenses/update}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @PutMapping("/update")
    @TrackFeature("ADDITIONAL_EXPENSE_UPDATE")
    public ResponseEntity<Object> updateAdditionalExpenses(@RequestBody AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.updateAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Updates multiple additional expenses in a single request.
     *
     * @param additionalExpensesDTO the list of DTOs containing details of the additional expenses to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated additional expenses data
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to update multiple additional expenses for the mill mitra application.
     * @apiNote {@code PUT /api/v1/mill-mitra/additional-expenses/update-all}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @PutMapping("/update-all") // TODO: APP USE
    @TrackFeature("ADDITIONAL_EXPENSES_UPDATE")
    public ResponseEntity<Object> updateAllAdditionalExpenses(@RequestBody List<AdditionalExpensesDTO> additionalExpensesDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.updateGroupAdditionalExpenses(additionalExpensesDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes additional expenses by their ID.
     *
     * @param id the ID of the additional expenses to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if the additional expenses with the specified ID are not found
     * @throws InvalidArgumentException if there is an issue with the request parameters
     * @implNote This method is used to delete additional expenses for the mill mitra application.
     * @apiNote {@code DELETE /api/v1/mill-mitra/additional-expenses/delete?id={id}}
     * @author SUNIT MAL
     * @since 24-10-2024
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteAdditionalExpenses(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(additionalExpensesService.deleteAdditionalExpenses(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

}
