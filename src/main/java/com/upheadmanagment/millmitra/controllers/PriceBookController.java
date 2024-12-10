/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.annotation.HasRole;
import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.PriceBookService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/mill-mitra/price-book")
@Tag(name = "Price-Book APIs")
public class PriceBookController {
    @Autowired
    private PriceBookService priceBookService;

    @HasRole({"ADMIN"})
    @PostMapping("/create")
    public ResponseEntity<Object> createPriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage("Price book created successfully");
        response.setData(priceBookService.save(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @HasRole({"ADMIN", "PURCHASE_HEAD"})
    @PostMapping("/update")
    public ResponseEntity<Object> updatePriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Price book updated successfully");
        response.setData(priceBookService.update(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @HasRole({"ADMIN", "PURCHASE_HEAD", "PURCHASE_EXECUTIVE"})
    @GetMapping("/all")
    public ResponseEntity<Object> getAllPriceBooks( @RequestParam(defaultValue = "0",required = false) int page,
                                                    @RequestParam(defaultValue = "10",required = false) int size) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage("Price books fetched successfully");
        response.setData(priceBookService.getAll(page, size));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
