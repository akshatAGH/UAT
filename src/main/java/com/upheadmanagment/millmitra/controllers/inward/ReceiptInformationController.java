/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inward;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inward.receipt.ReceiptInformationDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inward.receipt.ReceiptInformationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(BaseController.BASE_URL + "/receipt-information")
@RequiredArgsConstructor
public class ReceiptInformationController {

    private final ReceiptInformationService service;

    @GetMapping("/get-all") // TODO : ADMIN USE
    public ResponseEntity<Object> getAll() {
        return new ResponseEntity<>(
                GlobalResponse.of(
                        200,
                        service.getAllReceipts(),
                        "Receipts fetched successfully"
                ), HttpStatus.OK
        );
    }

    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody ReceiptInformationDTO receiptInformation) {
        return new ResponseEntity<>(
                GlobalResponse.of(
                        200,
                        service.createReceipt(receiptInformation),
                        "Receipt created successfully"
                ), HttpStatus.OK
        );
    }

    @PutMapping("/update")
    public ResponseEntity<Object> update(@RequestBody ReceiptInformationDTO receiptInformation) throws EntityNotFoundException {
        return new ResponseEntity<>(
                GlobalResponse.of(
                        200,
                        service.updateReceipt(receiptInformation),
                        "Receipt updated successfully"
                ), HttpStatus.OK
        );
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Object> delete(@PathVariable Long id) throws EntityNotFoundException {
        service.deleteReceipt(id);
        return new ResponseEntity<>(
                GlobalResponse.of(
                        200,
                        null,
                        "Receipt deleted successfully"
                ), HttpStatus.OK
        );
    }
}

