/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.sauda;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaIdParamsDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.sauda.sales.ProductSaudaIdParamsService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/productSaudaIdParams")
public class ProductSaudaIdParamsController {

    @Autowired
    private ProductSaudaIdParamsService productSaudaIdParamsService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new ProductSaudaIdParams record.
     *
     * @param productSaudaIdParamsDTO the DTO containing details for the ProductSaudaIdParams to be created
     * @return ResponseEntity containing a GlobalResponse with the created ProductSaudaIdParams details
     * @implNote This endpoint allows the creation of a new ProductSaudaIdParams record in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/productSaudaIdParams/create}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws AppException if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createProductSaudaIdParams(@RequestBody @Valid ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(productSaudaIdParamsService.createProductSaudaIdParams(productSaudaIdParamsDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all ProductSaudaIdParams record.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all ProductSaudaIdParams record
     * @implNote This endpoint fetches all ProductSaudaIdParams record from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/productSaudaIdParams/getAll}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws InvalidArgumentException if an error occurs while fetching the data
     */
    @GetMapping("/getAll")
    public ResponseEntity<Object> getAllProductSaudaIdParams() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(productSaudaIdParamsService.getAllProductSaudaIdParams());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Updates an existing ProductSaudaIdParams record.
     *
     * @param productSaudaIdParamsDTO the DTO containing updated details for the ProductSaudaIdParams
     * @return ResponseEntity containing a GlobalResponse with the updated ProductSaudaIdParams details
     * @implNote This endpoint allows the update of an existing ProductSaudaIdParams record in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/productSaudaIdParams/update}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws EntityNotFoundException if no ProductSaudaIdParams is found with the given ID
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws AppException if an application-specific error occurs
     */
    @PutMapping("/update")
    public ResponseEntity<Object> updateProductSaudaIdParams(@RequestBody @Valid ProductSaudaIdParamsDTO productSaudaIdParamsDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(productSaudaIdParamsService.updateProductSaudaIdParams(productSaudaIdParamsDTO));
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes a ProductSaudaIdParams record by its ID.
     *
     * @param id the ID of the ProductSaudaIdParams to be deleted
     * @return ResponseEntity containing a GlobalResponse indicating success
     * @implNote This endpoint allows deletion of a ProductSaudaIdParams record based on the provided ID.
     * @apiNote {@code DELETE /api/v1/mill-mitra/productSaudaIdParams/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     * @throws EntityNotFoundException if no ProductSaudaIdParams is found with the given ID
     * @throws InvalidArgumentException if the provided ID is invalid
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteProductSaudaIdParams(@Valid @RequestParam(name = "id", required = true) Long id) throws EntityNotFoundException, InvalidArgumentException {
        productSaudaIdParamsService.deleteProductSaudaIdParams(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
