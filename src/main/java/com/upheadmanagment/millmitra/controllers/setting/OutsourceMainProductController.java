/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.setting;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.OutsourceMainProductDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.setting.sales.OutsourceMainProductService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping(BaseController.BASE_URL + "/outsource-main-product")
public class OutsourceMainProductController {
    @Autowired
    private OutsourceMainProductService outsourceMainProductService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieves all outsource main products.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all outsource main products
     * @implNote This endpoint fetches all outsource main products from the system.
     * @apiNote {@code GET /api/v1/mill-mitra/outsource-main-product/get-all}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getAllOutsourceMainProduct() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.getAllOutsourceMainProducts());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a new outsource main product.
     *
     * @param outsourceMainProductDTO the OutsourceMainProductDTO containing details for the outsource main product to be created
     * @return ResponseEntity containing a GlobalResponse with the created outsource main product details
     * @throws EntityNotFoundException if the associated product is not found
     * @implNote This endpoint allows the creation of a new outsource main product in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/outsource-main-product/create}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PostMapping("/create")
    @TrackFeature("OUTSOURCE_MAIN_PRODUCT_CREATE")
    public ResponseEntity<Object> createOutsourceMainProduct(@RequestBody OutsourceMainProductDTO outsourceMainProductDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.createOutsourceMainProduct(outsourceMainProductDTO));
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing outsource main product.
     *
     * @param outsourceMainProductDTO the OutsourceMainProductDTO containing updated details for the outsource main product
     * @return ResponseEntity containing a GlobalResponse with the updated outsource main product details
     * @throws EntityNotFoundException if the outsource main product to be updated is not found
     * @implNote This endpoint allows the update of an existing outsource main product in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/outsource-main-product/update}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PutMapping("/update")
    @TrackFeature("OUTSOURCE_MAIN_PRODUCT_UPDATE")
    public ResponseEntity<Object> updateOutsourceMainProduct(@RequestBody OutsourceMainProductDTO outsourceMainProductDTO) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.updateOutsourceMainProduct(outsourceMainProductDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Bulk updates a list of outsource main products.
     *
     * @param outsourceMainProductDTO the list of OutsourceMainProductDTO containing details for the outsource main products to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated outsource main product details
     * @implNote This endpoint allows batch updating of multiple outsource main products in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/outsource-main-product/update-all}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @PutMapping("/update-all")
    @TrackFeature("OUTSOURCE_MAIN_PRODUCT_BULK_UPDATE")
    public ResponseEntity<Object> updateBulkOutsourceMainProduct(@RequestBody List<OutsourceMainProductDTO> outsourceMainProductDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.bulkUpdateOutsourceMainProduct(outsourceMainProductDTO));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves an outsource main product by its ID.
     *
     * @param requestId the ID of the outsource main product to be retrieved
     * @return ResponseEntity containing a GlobalResponse with the outsource main product details
     * @throws EntityNotFoundException if no outsource main product is found with the given ID
     * @implNote This endpoint fetches an outsource main product record based on the provided ID.
     * @apiNote {@code GET /api/v1/mill-mitra/outsource-main-product/get-by-id?requestId={requestId}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getOutsourceMainProductById(@RequestParam Long requestId) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.getOutsourceMainProductById(requestId));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes an outsource main product by its ID.
     *
     * @param id the ID of the outsource main product to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws EntityNotFoundException if no outsource main product is found with the given ID
     * @implNote This endpoint allows the deletion of an outsource main product record in the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/outsource-main-product/delete?id={id}}
     * @author SUNIT MAL
     * @since 13-01-26
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteOutsourceMainProduct(@RequestParam Long id) throws EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(outsourceMainProductService.deleteOutsourceMainProduct(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
