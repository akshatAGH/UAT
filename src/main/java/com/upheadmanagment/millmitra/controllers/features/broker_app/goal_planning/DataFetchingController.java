/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.auth.UserDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.service.features.broker_app.goal_planning.DataFetching;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * DataFetchingController - Controller for fetching data related to goal planning.
 *
 * @author AKSHAT GARG
 * @implNote For Documentation refer to DataFetching Feature Documentation [docs/features/DataFetching.md]
 * @since 09-12-25
 */
@RestController
@RequestMapping(BaseController.BASE_URL_FEATURE + "/data-fetching")
@RequiredArgsConstructor
public class DataFetchingController implements BaseController {

    private final DataFetching dataFetching;
    private final MassagesUtil massagesUtil;

    /**
     * getAllSalesExecutive - Retrieves all sales executives with optional search and pagination.
     *
     * @param search Optional search string to filter by name/username.
     * @param page   Optional page number (0-based).
     * @param size   Optional number of items per page.
     * @return ResponseEntity containing list of sales executives.
     */
    @GetMapping("/sales-executives")
    public ResponseEntity<GlobalResponse<List<UserDTO>>> getAllSalesExecutive(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        GlobalResponse<List<UserDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dataFetching.findAllSalesExecutive(search, page, size));
        return ResponseEntity.ok(response);
    }

    /**
     * getAllProducts - Retrieves all products with optional internal brand filter.
     *
     * @param internalProduct If true, returns only internal brand products.
     * @return ResponseEntity containing list of products.
     */
    @GetMapping("/products")
    public ResponseEntity<GlobalResponse<List<ProductBagMappingDTO>>> getAllProducts(
            @RequestParam(defaultValue = "false") boolean internalProduct) {
        GlobalResponse<List<ProductBagMappingDTO>> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(dataFetching.getAllProducts(internalProduct));
        return ResponseEntity.ok(response);
    }
}

