/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controller;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.InboundingRequestDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.ProductDetailsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mill-mitra/inbounding")
public class ProductDetailsController {
    @Autowired
    private ProductDetailsService productDetailsService;

    @PostMapping("/create")
    public ResponseEntity<GlobalResponse<Object>> saveProductDetails(@RequestBody InboundingRequestDTO requestDTO) throws AppException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Product details saved successfully");
        response.setData(productDetailsService.saveProductDetails(requestDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
