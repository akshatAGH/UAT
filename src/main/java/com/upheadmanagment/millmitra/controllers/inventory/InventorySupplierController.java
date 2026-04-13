/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventorySupplierDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inventory.InventorySupplierService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing inventory suppliers.
 *
 * <p>Base URL: {@code /api/v1/mill-mitra/inventory/suppliers}</p>
 *
 * <ul>
 *   <li>GET    /get                      – list all (optional pagination + search)</li>
 *   <li>GET    /get-by-id?id={id}        – fetch by ID</li>
 *   <li>POST   /create                   – create supplier</li>
 *   <li>PUT    /update                   – update supplier</li>
 *   <li>DELETE /delete?id={id}           – soft-delete supplier</li>
 * </ul>
 *
 * @author SUNIT MAL
 * @since 10-04-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/inventory/suppliers")
public class InventorySupplierController implements BaseController {

    @Autowired
    private InventorySupplierService inventorySupplierService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieve all inventory suppliers with optional pagination and search.
     *
     * @param page   0-based page number (default 0)
     * @param size   page size; 0 returns all records without paging
     * @param search optional keyword filter (name, contact, GST, PAN)
     * @return paginated or full list of suppliers
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/suppliers/get}
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAll(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
            @RequestParam(name = "search", required = false) String search) {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inventorySupplierService.getAllSuppliers(page, size, search));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve a single inventory supplier by ID.
     *
     * @param id supplier ID
     * @return supplier details
     * @throws EntityNotFoundException if no supplier found with given id
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/suppliers/get-by-id?id={id}}
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id)
            throws EntityNotFoundException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inventorySupplierService.getSupplierById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Create a new inventory supplier.
     *
     * @param dto supplier data (name and contactNumber are required)
     * @return created supplier
     * @throws AppException if GST No or PAN No already exists
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/suppliers/create}
     */
    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody @Valid InventorySupplierDTO dto)
            throws AppException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inventorySupplierService.createSupplier(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update an existing inventory supplier.
     *
     * @param dto supplier data with {@code id} set
     * @return updated supplier
     * @throws EntityNotFoundException if supplier not found
     * @throws AppException            if GST No or PAN No conflicts with another record
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory/suppliers/update}
     */
    @PutMapping("/update")
    public ResponseEntity<Object> update(@RequestBody InventorySupplierDTO dto)
            throws EntityNotFoundException, AppException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(inventorySupplierService.updateSupplier(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * Soft-delete an inventory supplier by ID.
     *
     * @param id supplier ID
     * @return 200 OK on success
     * @throws EntityNotFoundException if supplier not found
     * @apiNote {@code DELETE /api/v1/mill-mitra/inventory/suppliers/delete?id={id}}
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> delete(@RequestParam(name = "id") Long id)
            throws EntityNotFoundException {

        inventorySupplierService.deleteSupplier(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }
}

