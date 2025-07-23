/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers;

import com.upheadmanagment.millmitra.dto.GlobalResponse;
import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.purchase.PriceBookService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mill-mitra/price-book")
public class PriceBookController {
    @Autowired
    private PriceBookService priceBookService;
    @Autowired
    private MassagesUtil massagesUtil;

    @PostMapping("/create")
    public ResponseEntity<Object> createPriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.save(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @PutMapping("/update")
    public ResponseEntity<Object> updatePriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.update(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/batch-update")
    public ResponseEntity<Object> batchUpdatePriceBook(@RequestBody List<PriceBookDTO> priceBookDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.batchUpdate(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/all")
    public ResponseEntity<Object> getAllPriceBooks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAll());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/get-in-format")
    public ResponseEntity<Object> getAllInFormatPriceBooks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAllInFormat());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/apk/get-in-format")
    public ResponseEntity<Object> getAllInFormatPriceBooksAPK() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAllInFormatAPK());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<Object> deletePriceBooks(@RequestParam(name = "id") Long id) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.delete(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @PutMapping("/revert")
    public ResponseEntity<Object> revertPriceBook(@RequestParam Long id) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.revertToPreviousVersion(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
