/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.contactmanagement;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.contactmanagement.SalesBrokerCustomerAndSegmentationService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/sales-customer")
public class SalesCustomerController {

    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all customers with optional pagination and state filtering.
     *
     * @param page  the page number to retrieve (default is 0)
     * @param size  the number of record per page (default is 0, which retrieves all record)
     * @param state the state to filter the results (optional)
     * @return ResponseEntity containing a GlobalResponse with the list of customers
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @implNote This endpoint fetches all customer information, optionally paginated and filtered by state.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-customer/get?page={page}&size={size}&state={state}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get") // TODO: APP USE
    public ResponseEntity<Object> getCustomer(@RequestParam(name = "page", defaultValue = "0", required = false) int page,
                                              @RequestParam(name = "size", defaultValue = "0", required = false) int size,
                                              @RequestParam(name = "state", required = false) String state,
                                              @RequestParam(name = "search", required = false) String search) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        if (size == 0)
            response.setData(salesBrokerCustomerAndSegmentationService.getAllCustomer(state, search));
        else
            response.setData(salesBrokerCustomerAndSegmentationService.getAllCustomer(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves customer information by ID.
     *
     * @param id the ID of the customer to retrieve
     * @return ResponseEntity containing a GlobalResponse with the customer details
     * @throws InvalidArgumentException if an error occurs while fetching the data
     * @throws EntityNotFoundException  if the customer with the specified ID is not found
     * @implNote This endpoint fetches customer information based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/sales-customer/get-by-id?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-by-id") // TODO: APP USE
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id) throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(salesBrokerCustomerAndSegmentationService.customerGetById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Creates a new customer.
     *
     * @param customerDto the DTO containing customer details
     * @return ResponseEntity containing a GlobalResponse with the created customer details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the provided data references an entity that does not exist
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the creation of a new customer in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/sales-customer/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createCustomer(@RequestBody @Valid CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(salesBrokerCustomerAndSegmentationService.createCustomer(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing customer.
     *
     * @param customerDto the DTO containing updated customer details
     * @return ResponseEntity containing a GlobalResponse with the updated customer details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the customer with the specified ID is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows updating an existing customer's information.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-customer/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update") // TODO: APP USE
    public ResponseEntity<Object> updateCustomer(@RequestBody CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.updateCustomer(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Deletes a customer by ID.
     *
     * @param id the ID of the customer to delete
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException  if the customer with the specified ID is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows the deletion of a customer from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/sales-customer/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteCustomer(@RequestParam(name = "id") Long id) throws EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.deleteCustomer(id));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Adds a customer to segments.
     *
     * @param customerDto the DTO containing customer details
     * @return ResponseEntity containing a GlobalResponse with the updated customer details
     * @throws AppException             if an application-specific error occurs
     * @throws EntityNotFoundException  if the customer or segment is not found
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @implNote This endpoint allows adding a customer to specified segments.
     * @apiNote {@code PUT /api/v1/mill-mitra/sales-customer/add-in-segment}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/add-in-segment")
    public ResponseEntity<Object> addInSegment(@RequestBody CustomerDto customerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(salesBrokerCustomerAndSegmentationService.addCustomerInSegments(customerDto));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}
